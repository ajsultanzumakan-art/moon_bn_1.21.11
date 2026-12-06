package com.moonbn.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Списки и счётчики утилит: слова и сообщение АвтоГГ, команды при входе, автосообщения, общее время игры. config/moon_bn_extra.json */
public final class ExtraData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Запись истории серверов. */
    public static final class ServerRecord {
        public String address = "";
        public long lastJoin;
        public int joins;
        public long seconds;
    }

    /** Запись истории сессий. */
    public static final class SessionRecord {
        public String server = "";
        public long start;
        public long seconds;
        public int hits;
        public int blocks;
    }

    private static final class Data {
        List<ServerRecord> servers = new ArrayList<>();
        List<SessionRecord> sessions = new ArrayList<>();
        List<String> ggWords = new ArrayList<>();
        String ggMessage = "gg";
        List<String> joinCommands = new ArrayList<>();
        List<String> autoMessages = new ArrayList<>();
        long totalSeconds;
        String cloudDir = "";
        List<String> favorites = new ArrayList<>();
        java.util.Map<String, String> serverConfigs = new java.util.LinkedHashMap<>();
        String sellCommand = "";
        int menuX = -1, menuY = -1;
        java.util.Map<String, int[]> panels = new java.util.LinkedHashMap<>();
    }

    public static final List<String> GG_WORDS = new ArrayList<>();
    public static final List<String> JOIN_COMMANDS = new ArrayList<>();
    public static final List<String> AUTO_MESSAGES = new ArrayList<>();
    public static final List<String> FAVORITES = new ArrayList<>();
    public static final java.util.Map<String, String> SERVER_CONFIGS = new java.util.LinkedHashMap<>();
    public static final List<ServerRecord> SERVERS = new ArrayList<>();
    public static final List<SessionRecord> SESSIONS = new ArrayList<>();
    public static String cloudDir = "";
    public static String sellCommand = "";
    /** Положение главного меню (-1 = по умолчанию) и окон настроек модулей: id -> {x, y}. */
    public static int menuX = -1, menuY = -1;
    public static final java.util.Map<String, int[]> PANELS = new java.util.LinkedHashMap<>();
    public static String ggMessage = "gg";
    public static long totalSeconds;

    private ExtraData() {}

    public static boolean isFavorite(String id) {
        return FAVORITES.contains(id);
    }

    public static void toggleFavorite(String id) {
        if (!FAVORITES.remove(id)) FAVORITES.add(id);
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn_extra.json");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) return;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Data d = GSON.fromJson(reader, Data.class);
            if (d == null) return;
            GG_WORDS.clear();
            JOIN_COMMANDS.clear();
            AUTO_MESSAGES.clear();
            FAVORITES.clear();
            SERVERS.clear();
            SESSIONS.clear();
            if (d.servers != null) SERVERS.addAll(d.servers);
            if (d.sessions != null) SESSIONS.addAll(d.sessions);
            SERVER_CONFIGS.clear();
            if (d.favorites != null) FAVORITES.addAll(d.favorites);
            if (d.serverConfigs != null) SERVER_CONFIGS.putAll(d.serverConfigs);
            if (d.ggWords != null) GG_WORDS.addAll(d.ggWords);
            if (d.joinCommands != null) JOIN_COMMANDS.addAll(d.joinCommands);
            if (d.autoMessages != null) AUTO_MESSAGES.addAll(d.autoMessages);
            if (d.ggMessage != null && !d.ggMessage.isBlank()) ggMessage = d.ggMessage;
            totalSeconds = Math.max(0L, d.totalSeconds);
            cloudDir = d.cloudDir == null ? "" : d.cloudDir;
            sellCommand = d.sellCommand == null ? "" : d.sellCommand;
            menuX = d.menuX;
            menuY = d.menuY;
            PANELS.clear();
            if (d.panels != null) PANELS.putAll(d.panels);
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось прочитать moon_bn_extra.json: " + e);
        }
    }

    public static void save() {
        Data d = new Data();
        d.ggWords = new ArrayList<>(GG_WORDS);
        d.joinCommands = new ArrayList<>(JOIN_COMMANDS);
        d.autoMessages = new ArrayList<>(AUTO_MESSAGES);
        d.ggMessage = ggMessage;
        d.totalSeconds = totalSeconds;
        d.cloudDir = cloudDir;
        d.sellCommand = sellCommand == null ? "" : sellCommand;
        d.menuX = menuX;
        d.menuY = menuY;
        d.panels = new java.util.LinkedHashMap<>(PANELS);
        d.favorites = new ArrayList<>(FAVORITES);
        d.servers = new ArrayList<>(SERVERS);
        d.sessions = new ArrayList<>(SESSIONS);
        d.serverConfigs = new java.util.LinkedHashMap<>(SERVER_CONFIGS);
        try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            GSON.toJson(d, writer);
        } catch (IOException e) {
            System.err.println("[moon_bn] Не удалось сохранить moon_bn_extra.json: " + e);
        }
    }
}
