package com.moonbn.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.moonbn.module.FeatureManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Профили настроек (например «ХвХ» и «Анархия») и сброс всего к умолчанию. Файл: config/moon_bn_profiles.json. */
public final class Profiles {
    public static final int COUNT = 3;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Profiles() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn_profiles.json");
    }

    private static JsonObject read() {
        Path path = file();
        if (!Files.exists(path)) return new JsonObject();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    public static boolean has(int slot) {
        return read().has(String.valueOf(slot));
    }

    public static void save(int slot) {
        JsonObject all = read();
        all.add(String.valueOf(slot), Config.exportModules());
        try {
            Files.writeString(file(), GSON.toJson(all), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось сохранить профиль: " + e);
        }
    }

    public static boolean load(int slot) {
        JsonObject all = read();
        String key = String.valueOf(slot);
        if (!all.has(key)) return false;
        Config.importModules(all.getAsJsonObject(key));
        Config.save();
        return true;
    }

    /** Сбросить все функции к настройкам по умолчанию (бинды предметов и друзья остаются). */
    public static void resetAll() {
        FeatureManager.init();
        Config.save();
    }
}
