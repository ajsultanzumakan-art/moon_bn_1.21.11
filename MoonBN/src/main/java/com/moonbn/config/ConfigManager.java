package com.moonbn.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.moonbn.hw.HwData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Именованные конфигурации в config/moon_bn_configs: сохранить, загрузить, удалить, переименовать, импорт и экспорт. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() {}

    private static Path dir() throws IOException {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("moon_bn_configs");
        Files.createDirectories(dir);
        return dir;
    }

    public static String clean(String name) {
        return name.replaceAll("[^\\p{L}\\p{N}_-]", "");
    }

    private static Path file(String name) throws IOException {
        return dir().resolve(clean(name) + ".json");
    }

    public static List<String> list() {
        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir())) {
            files.forEach(p -> {
                String n = p.getFileName().toString();
                if (n.endsWith(".json")) names.add(n.substring(0, n.length() - 5));
            });
        } catch (IOException ignored) {
        }
        names.sort(String::compareToIgnoreCase);
        return names;
    }

    /** Собирает JSON выбранной части: все функции, только HUD (двигаемые элементы) или только ХВ Хелпер. */
    private static JsonObject build(String scope) {
        JsonObject all = Config.exportModules();
        JsonObject modules = new JsonObject();
        for (Feature f : FeatureManager.all()) {
            boolean take = switch (scope) {
                case "худ" -> f.isMovable();
                case "хв" -> f.getCategory() == Category.HW;
                default -> true;
            };
            if (take && all.has(f.getId())) modules.add(f.getId(), all.get(f.getId()));
        }
        JsonObject root = new JsonObject();
        root.addProperty("scope", scope);
        root.add("modules", modules);
        if (scope.equals("хв") || scope.equals("все")) {
            root.addProperty("buyCommand", HwData.buyCommand);
            root.add("buy", GSON.toJsonTree(HwData.BUY));
        }
        return root;
    }

    public static String normalizeScope(String text) {
        if (text == null) return "все";
        return switch (text.toLowerCase()) {
            case "худ", "hud" -> "худ";
            case "хв", "hw" -> "хв";
            default -> "все";
        };
    }

    public static void save(String name, String scope) throws IOException {
        Files.writeString(file(name), GSON.toJson(build(scope)), StandardCharsets.UTF_8);
    }

    public static String json(String name) throws IOException {
        return Files.readString(file(name), StandardCharsets.UTF_8);
    }

    public static boolean exists(String name) {
        try {
            return Files.exists(file(name));
        } catch (IOException e) {
            return false;
        }
    }

    public static void load(String name) throws IOException {
        apply(json(name));
    }

    /** Применяет конфигурацию из текста JSON (из файла или буфера обмена). */
    public static void apply(String text) {
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        if (root.has("modules")) Config.importModules(root.getAsJsonObject("modules"));
        if (root.has("buyCommand")) HwData.buyCommand = root.get("buyCommand").getAsString();
        if (root.has("buy")) {
            List<HwData.BuyItem> items = GSON.fromJson(root.get("buy"), new TypeToken<List<HwData.BuyItem>>() {}.getType());
            HwData.BUY.clear();
            if (items != null) HwData.BUY.addAll(items);
            HwData.save();
        }
        Config.save();
    }

    public static boolean delete(String name) throws IOException {
        return Files.deleteIfExists(file(name));
    }

    public static boolean rename(String from, String to) throws IOException {
        Path source = file(from);
        Path target = file(to);
        if (!Files.exists(source) || Files.exists(target)) return false;
        Files.move(source, target);
        return true;
    }

    public static boolean copy(String from, String to) throws IOException {
        Path source = file(from);
        Path target = file(to);
        if (!Files.exists(source) || Files.exists(target) || clean(to).isEmpty()) return false;
        Files.copy(source, target);
        return true;
    }

    /** Готовые профили: каждый включает и настраивает реально существующие функции. {id, название, описание} */
    public static final String[][] READY = {
            {"phone", "Лёгкий (телефон)", "Оптимизация FPS на самом лёгком профиле, тяжёлые визуалы выключены"},
            {"visual", "Визуал", "Контур, ХП-ESP, цель, шляпа, звук удара и следы"},
            {"hud", "Только HUD", "CPS, клавиши, статистика, эффекты, броня и список функций"},
            {"training", "Тренировка боя (свой сервер)", "Цель, звук удара, CPS, клавиши, команды и боты исключены. Бой сам не включается"},
            {"survival", "Выживание", "Автоеда, автоинструмент, броня, яркость"},
    };

    private static void on(String id, boolean value) {
        Feature f = FeatureManager.get(id);
        if (f != null && f.isEnabled() != value) f.setEnabledSilently(value);
    }

    private static void num(String id, String setting, double value) {
        Feature f = FeatureManager.get(id);
        if (f == null) return;
        for (com.moonbn.module.setting.Setting s : f.getSettings()) {
            if (s.getId().equals(setting) && s instanceof com.moonbn.module.setting.NumberSetting n) n.set(value);
        }
    }

    public static boolean applyReady(String id) {
        switch (id) {
            case "phone" -> {
                on("fpsboost", true);
                num("fpsboost", "profile", 4);
                for (String f : new String[]{"chinahat", "breadcrumbs", "skeletonesp", "outlineesp", "healthesp", "blockoverlay", "chunkborders"}) on(f, false);
            }
            case "visual" -> {
                for (String f : new String[]{"outlineesp", "healthesp", "targetesp", "chinahat", "hitsound", "breadcrumbs"}) on(f, true);
            }
            case "hud" -> {
                for (String f : new String[]{"cpsdisplay", "keystrokes", "sessionstats", "potionhud", "armorhud", "modulelist"}) on(f, true);
            }
            case "training" -> {
                for (String f : new String[]{"targethud", "hitsound", "cpsdisplay", "keystrokes", "teams", "antibot", "targetesp"}) on(f, true);
            }
            case "survival" -> {
                for (String f : new String[]{"autoeat", "autotool", "armorhud", "fullbright"}) on(f, true);
            }
            default -> {
                return false;
            }
        }
        Config.save();
        return true;
    }

    /** Список включённых функций конфига для предпросмотра. */
    public static List<String> preview(String name) {
        List<String> out = new ArrayList<>();
        try {
            JsonObject root = JsonParser.parseString(json(name)).getAsJsonObject();
            out.add("Часть: " + (root.has("scope") ? root.get("scope").getAsString() : "все"));
            JsonObject modules = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            List<String> enabled = new ArrayList<>();
            for (Feature f : FeatureManager.all()) {
                if (modules.has(f.getId()) && modules.getAsJsonObject(f.getId()).has("enabled")
                        && modules.getAsJsonObject(f.getId()).get("enabled").getAsBoolean()) enabled.add(f.getName());
            }
            out.add("Функций в конфиге: " + modules.size() + ", включено: " + enabled.size());
            out.add(String.join(", ", enabled));
            if (root.has("buy")) out.add("Список автопокупки: " + root.getAsJsonArray("buy").size() + " предметов");
        } catch (Exception e) {
            out.add("! Не удалось прочитать: " + e.getMessage());
        }
        return out;
    }

    public static void importText(String name, String text) throws IOException {
        JsonParser.parseString(text).getAsJsonObject(); // проверяем, что это корректный JSON-объект
        Files.writeString(file(name), text, StandardCharsets.UTF_8);
    }
}
