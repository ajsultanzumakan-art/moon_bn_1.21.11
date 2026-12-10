package com.moonbn.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.moonbn.hw.HwData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.ColorSetting;
import com.moonbn.module.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Управление конфигами: готовые профили, свои конфиги, копирование, импорт и экспорт через буфер, привязка к серверу. */
public class ConfigManager {

    /** Готовые профили: {id, название, описание} */
    public static final String[][] READY = {
            {"hvh", "HVH", "Агрессивный профиль для PvP с авто-критом, велосити и автощитом."},
            {"phone", "Телефон", "Мягкий профиль для слабых устройств с оптимизацией FPS."},
            {"default", "Стандарт", "Сбалансированный профиль для комфортной игры."},
    };

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() {}

    /** Папка с конфигами: config/moon_bn/configs/ */
    private static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn").resolve("configs");
    }

    private static Path file(String name) {
        return dir().resolve(name + ".json");
    }

    /** Список имён своих конфигов. */
    public static List<String> list() {
        List<String> names = new ArrayList<>();
        try {
            Path d = dir();
            if (!Files.exists(d)) return names;
            try (Stream<Path> stream = Files.list(d)) {
                stream.filter(Files::isRegularFile)
                      .map(p -> p.getFileName().toString())
                      .filter(s -> s.endsWith(".json"))
                      .map(s -> s.substring(0, s.length() - 5))
                      .forEach(names::add);
            }
        } catch (IOException ignored) {}
        return names;
    }

    /** Проверить, существует ли конфиг с таким именем. */
    public static boolean exists(String name) {
        return Files.exists(file(name));
    }

    /** Очистить имя конфига от недопустимых символов. */
    public static String clean(String text) {
        if (text == null) return "";
        return text.trim().replaceAll("[^a-zA-Z0-9_.-]", "_");
    }

    /** Загрузить конфиг по имени. */
    public static void load(String name) {
        Path p = file(name);
        if (!Files.exists(p)) throw new IllegalArgumentException("Конфиг не найден: " + name);
        try (java.io.Reader reader = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.has("modules")) Config.importModules(root.getAsJsonObject("modules"));
            if (root.has("itemBinds")) {
                com.moonbn.bind.BindManager.ITEM_BINDS.clear();
                for (JsonElement el : root.getAsJsonArray("itemBinds")) {
                    JsonObject o = el.getAsJsonObject();
                    com.moonbn.bind.BindManager.ITEM_BINDS.add(
                            new com.moonbn.bind.ItemBind(o.get("key").getAsInt(), o.get("item").getAsString()));
                }
            }
            if (root.has("friends")) {
                com.moonbn.friends.FriendManager.clear();
                for (JsonElement el : root.getAsJsonArray("friends")) {
                    com.moonbn.friends.FriendManager.add(el.getAsString());
                }
            }
            if (root.has("swapName")) com.moonbn.module.impl.AutoSwap.setNameB(root.get("swapName").getAsString());
        } catch (Exception e) {
            throw new RuntimeException("Не удалось загрузить конфиг: " + e.getMessage(), e);
        }
    }

    /** Сохранить свой конфиг с указанной областью. */
    public static void save(String name, String scope) {
        String clean = clean(name);
        if (clean.isEmpty()) throw new IllegalArgumentException("Имя конфига пусто");
        try {
            Files.createDirectories(dir());
            JsonObject root = new JsonObject();
            root.add("modules", Config.exportModules());

            JsonArray binds = new JsonArray();
            for (com.moonbn.bind.ItemBind bind : com.moonbn.bind.BindManager.ITEM_BINDS) {
                JsonObject o = new JsonObject();
                o.addProperty("key", bind.key);
                o.addProperty("item", bind.item);
                binds.add(o);
            }
            root.add("itemBinds", binds);

            JsonArray friends = new JsonArray();
            for (String f : com.moonbn.friends.FriendManager.all()) friends.add(f);
            root.add("friends", friends);

            root.addProperty("swapName", com.moonbn.module.impl.AutoSwap.nameB());

            Files.writeString(file(clean), GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось сохранить конфиг: " + e.getMessage(), e);
        }
    }

    /** Копировать конфиг. Возвращает false, если цель занята или некорректна. */
    public static boolean copy(String from, String to) {
        String cleanTo = clean(to);
        if (cleanTo.isEmpty() || exists(cleanTo)) return false;
        Path src = file(from);
        if (!Files.exists(src)) return false;
        try {
            Files.copy(src, file(cleanTo));
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    /** Переименовать конфиг. Возвращает false, если цель занята или некорректна. */
    public static boolean rename(String from, String to) {
        String cleanTo = clean(to);
        if (cleanTo.isEmpty() || cleanTo.equals(from) || exists(cleanTo)) return false;
        Path src = file(from);
        if (!Files.exists(src)) return false;
        try {
            Files.move(src, file(cleanTo));
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    /** Получить JSON-строку конфига. */
    public static String json(String name) {
        Path p = file(name);
        if (!Files.exists(p)) throw new IllegalArgumentException("Конфиг не найден: " + name);
        try {
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось прочитать конфиг: " + e.getMessage(), e);
        }
    }

    /** Импортировать конфиг из текста (JSON). */
    public static void importText(String name, String text) {
        String clean = clean(name);
        if (clean.isEmpty()) throw new IllegalArgumentException("Имя конфига пусто");
        try {
            JsonParser.parseString(text); // валидация JSON
        } catch (Exception e) {
            throw new IllegalArgumentException("Некорректный JSON: " + e.getMessage());
        }
        try {
            Files.createDirectories(dir());
            Files.writeString(file(clean), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось импортировать конфиг: " + e.getMessage(), e);
        }
    }

    /** Удалить конфиг. Возвращает true, если файл существовал и был удалён. */
    public static boolean delete(String name) {
        try {
            return Files.deleteIfExists(file(name));
        } catch (IOException ignored) {
            return false;
        }
    }

    /** Применить готовый профиль по ID. */
    public static void applyReady(String id) {
        switch (id) {
            case "hvh" -> Presets.apply("hvh", true);
            case "phone" -> Presets.apply("phone", true);
            case "default" -> Presets.apply("default", true);
            default -> throw new IllegalArgumentException("Неизвестный профиль: " + id);
        }
        Config.save();
    }

    /** Краткое описание профиля для предпросмотра. */
    public static List<String> preview(String name) {
        List<String> lines = new ArrayList<>();
        for (String[] r : READY) if (r[0].equals(name)) lines.add(r[2]);
        Path p = file(name);
        if (Files.exists(p)) {
            try {
                JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                if (root.has("modules")) {
                    JsonObject modules = root.getAsJsonObject("modules");
                    int enabled = 0;
                    for (String key : modules.keySet()) {
                        JsonObject o = modules.getAsJsonObject(key);
                        if (o.has("enabled") && o.get("enabled").getAsBoolean()) enabled++;
                    }
                    lines.add("Модулей включено: " + enabled);
                }
            } catch (IOException ignored) {}
        }
        return lines;
    }

    /** Нормализовать область сохранения. */
    public static String normalizeScope(String scope) {
        if (scope == null) return "все";
        switch (scope.toLowerCase()) {
            case "все": return "все";
            case "худ": return "худ";
            case "хв": return "хв";
            default: return "все";
        }
    }
}
