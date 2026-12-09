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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ConfigManager {

    private final Path configPath;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<Setting<?>> loadedSettings = new ArrayList<>();

    public ConfigManager() {
        this.configPath = Path.of("config/moon_bn.json");
        load();
    }

    public void load() {
        try (Stream<String> lines = Files.lines(configPath)) {
            StringBuilder sb = new StringBuilder();
            for (String line : lines) {
                sb.append(line);
            }
            if (sb.length() > 0) {
                JsonObject json = JsonParser.parseString(sb.toString()).getAsJsonObject();
                for (String key : json.keySet()) {
                    String jsonData = json.get(key).toString();
                    Setting<?> setting = gson.fromJson(jsonData, Setting.class);
                    settings.add(setting);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void save() {
        try {
            JsonObject json = new JsonObject();
            for (Setting<?> setting : settings) {
                json.add(setting.name, gson.toJsonTree(setting));
            }
            Path dir = configPath.getParent();
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            Files.writeString(configPath, gson.toJson(json), StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public List<Setting<?>> getSettings() {
        return settings;
    }

    public List<Setting<?>> getLoadedSettings() {
        return loadedSettings;
    }
}