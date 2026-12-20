package com.moonbn.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.moonbn.bind.BindManager;
import com.moonbn.bind.ItemBind;
import com.moonbn.bind.ItemPresets;
import com.moonbn.friends.FriendManager;
import com.moonbn.module.impl.AutoSwap;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.Setting;
import com.moonbn.module.setting.StringSetting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Сохранение настроек в config/moon_bn.json. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn.json");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) {
            // Пример бинда: эндер-жемчуг, клавишу назначаешь в меню (вкладка «Бинды»)
            BindManager.ITEM_BINDS.clear();
            BindManager.ITEM_BINDS.add(new ItemBind(-1, ItemPresets.DEFAULT));
            Presets.apply("hvh", false);
            save();
            return;
        }

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

            JsonObject modules = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Feature f : FeatureManager.all()) {
                if (!modules.has(f.getId())) continue;
                JsonObject o = modules.getAsJsonObject(f.getId());

                if (o.has("enabled")) f.setEnabledSilently(o.get("enabled").getAsBoolean());
                if (o.has("key")) f.setKey(o.get("key").getAsInt());

                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting setting : f.getSettings()) {
                        if (!s.has(setting.getId())) continue;
                        if (setting instanceof BooleanSetting b) b.set(s.get(setting.getId()).getAsBoolean());
                        else if (setting instanceof NumberSetting n) n.set(s.get(setting.getId()).getAsDouble());
                        else if (setting instanceof StringSetting ss) ss.set(s.get(setting.getId()).getAsString());
                    }
                }
            }

            BindManager.ITEM_BINDS.clear();
            if (root.has("itemBinds")) {
                for (JsonElement element : root.getAsJsonArray("itemBinds")) {
                    JsonObject o = element.getAsJsonObject();
                    BindManager.ITEM_BINDS.add(new ItemBind(o.get("key").getAsInt(), o.get("item").getAsString()));
                }
            }
            if (root.has("swapName")) AutoSwap.setNameB(root.get("swapName").getAsString());
            FriendManager.clear();
            if (root.has("friends")) {
                for (JsonElement element : root.getAsJsonArray("friends")) {
                    FriendManager.add(element.getAsString());
                }
            }
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось прочитать конфиг: " + e);
        }
    }

    /** Настройки всех функций одним объектом (для профилей). */
    public static JsonObject exportModules() {
        JsonObject modules = new JsonObject();
        for (Feature f : FeatureManager.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", f.isEnabled());
            o.addProperty("key", f.getKey());
            JsonObject s = new JsonObject();
            for (Setting setting : f.getSettings()) {
                if (setting instanceof BooleanSetting b) s.addProperty(setting.getId(), b.get());
                else if (setting instanceof NumberSetting n) s.addProperty(setting.getId(), n.get());
                else if (setting instanceof StringSetting ss) s.addProperty(setting.getId(), ss.get());
            }
            o.add("settings", s);
            modules.add(f.getId(), o);
        }
        return modules;
    }

    /** Применить настройки функций из объекта (из профиля). */
    public static void importModules(JsonObject modules) {
        for (Feature f : FeatureManager.all()) {
            if (!modules.has(f.getId())) continue;
            JsonObject o = modules.getAsJsonObject(f.getId());
            if (o.has("enabled")) f.setEnabledSilently(o.get("enabled").getAsBoolean());
            if (o.has("key")) f.setKey(o.get("key").getAsInt());
            if (o.has("settings")) {
                JsonObject s = o.getAsJsonObject("settings");
                for (Setting setting : f.getSettings()) {
                    if (!s.has(setting.getId())) continue;
                    if (setting instanceof BooleanSetting b) b.set(s.get(setting.getId()).getAsBoolean());
                    else if (setting instanceof NumberSetting n) n.set(s.get(setting.getId()).getAsDouble());
                    else if (setting instanceof StringSetting ss) ss.set(s.get(setting.getId()).getAsString());
                }
            }
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();

        JsonObject modules = new JsonObject();
        for (Feature f : FeatureManager.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", f.isEnabled());
            o.addProperty("key", f.getKey());

            JsonObject s = new JsonObject();
            for (Setting setting : f.getSettings()) {
                if (setting instanceof BooleanSetting b) s.addProperty(setting.getId(), b.get());
                else if (setting instanceof NumberSetting n) s.addProperty(setting.getId(), n.get());
                else if (setting instanceof StringSetting ss) s.addProperty(setting.getId(), ss.get());
            }
            o.add("settings", s);
            modules.add(f.getId(), o);
        }
        root.add("modules", modules);

        JsonArray binds = new JsonArray();
        for (ItemBind bind : BindManager.ITEM_BINDS) {
            JsonObject o = new JsonObject();
            o.addProperty("key", bind.key);
            o.addProperty("item", bind.item);
            binds.add(o);
        }
        root.add("itemBinds", binds);

        JsonArray friends = new JsonArray();
        for (String name : FriendManager.all()) friends.add(name);
        root.add("friends", friends);
        root.addProperty("swapName", AutoSwap.nameB());

        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[moon_bn] Не удалось сохранить конфиг: " + e);
        }
    }
}
