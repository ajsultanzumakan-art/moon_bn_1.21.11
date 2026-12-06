package com.moonbn.hw;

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

/** Данные ХВ Хелпера: список автопокупки и события. Хранятся в config/moon_bn_hw.json. */
public final class HwData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Предмет автопокупки. */
    public static final class BuyItem {
        public String name = "";
        public long maxPrice;
        public int count = 1;
        public boolean enabled = true;
        /** Слова, которые обязаны быть в названии или описании предмета (через пробел). */
        public String require = "";
        /** Слова, при наличии которых предмет пропускается. */
        public String exclude = "";
    }

    /** Событие таймера. at: момент начала в миллисекундах (Unix). */
    public static final class EventItem {
        public String name = "";
        public long at;
        public boolean daily;
        public int hour;
        public int minute;
        public int notified;
    }

    private static final class Data {
        String buyCommand = "ah";
        String skinName = "";
        String friendSkin = "";
        List<BuyItem> buy = new ArrayList<>();
        List<EventItem> events = new ArrayList<>();
        List<String> staff = new ArrayList<>();
        List<String> chatWords = new ArrayList<>();
        java.util.Map<String, List<BuyItem>> lists = new java.util.LinkedHashMap<>();
        String activeList = "Основной";
    }

    public static final List<BuyItem> BUY = new ArrayList<>();
    public static final List<EventItem> EVENTS = new ArrayList<>();
    public static final List<String> STAFF = new ArrayList<>();
    public static final List<String> CHAT_WORDS = new ArrayList<>();
    /** Несколько списков покупок. BUY всегда содержит предметы активного списка. */
    public static final java.util.Map<String, List<BuyItem>> LISTS = new java.util.LinkedHashMap<>();
    public static String activeList = "Основной";
    public static String buyCommand = "ah";
    public static String skinName = "";
    public static String friendSkin = "";

    private HwData() {}

    /** Имена всех списков покупок. */
    public static List<String> listNames() {
        LISTS.putIfAbsent(activeList, new ArrayList<>(BUY));
        return new ArrayList<>(LISTS.keySet());
    }

    /** Переключиться на другой список (создаёт пустой, если такого нет). */
    public static void switchList(String name) {
        if (name == null || name.isBlank() || name.equals(activeList)) return;
        LISTS.put(activeList, new ArrayList<>(BUY));
        List<BuyItem> target = LISTS.computeIfAbsent(name, k -> new ArrayList<>());
        BUY.clear();
        BUY.addAll(target);
        activeList = name;
        save();
    }

    /** Удалить список. Основной (последний оставшийся) удалить нельзя. */
    public static boolean deleteList(String name) {
        LISTS.put(activeList, new ArrayList<>(BUY));
        if (LISTS.size() <= 1 || !LISTS.containsKey(name)) return false;
        LISTS.remove(name);
        if (name.equals(activeList)) {
            String next = LISTS.keySet().iterator().next();
            activeList = next;
            BUY.clear();
            BUY.addAll(LISTS.get(next));
        }
        save();
        return true;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn_hw.json");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) return;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data == null) return;
            BUY.clear();
            EVENTS.clear();
            if (data.buy != null) BUY.addAll(data.buy);
            if (data.events != null) EVENTS.addAll(data.events);
            STAFF.clear();
            CHAT_WORDS.clear();
            if (data.staff != null) STAFF.addAll(data.staff);
            if (data.chatWords != null) CHAT_WORDS.addAll(data.chatWords);
            LISTS.clear();
            if (data.lists != null) LISTS.putAll(data.lists);
            if (data.activeList != null && !data.activeList.isBlank()) activeList = data.activeList;
            if (LISTS.containsKey(activeList) && LISTS.get(activeList) != null && data.lists != null && !data.lists.isEmpty()) {
                BUY.clear();
                BUY.addAll(LISTS.get(activeList));
            }
            LISTS.put(activeList, new ArrayList<>(BUY));
            if (data.buyCommand != null && !data.buyCommand.isBlank()) buyCommand = data.buyCommand;
            skinName = data.skinName == null ? "" : data.skinName;
            friendSkin = data.friendSkin == null ? "" : data.friendSkin;
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось прочитать данные ХВ Хелпера: " + e);
        }
    }

    public static void save() {
        Data data = new Data();
        data.buyCommand = buyCommand;
        data.skinName = skinName;
        data.friendSkin = friendSkin;
        LISTS.put(activeList, new ArrayList<>(BUY));
        data.lists = new java.util.LinkedHashMap<>(LISTS);
        data.activeList = activeList;
        data.buy = new ArrayList<>(BUY);
        data.events = new ArrayList<>(EVENTS);
        data.staff = new ArrayList<>(STAFF);
        data.chatWords = new ArrayList<>(CHAT_WORDS);
        try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            GSON.toJson(data, writer);
        } catch (IOException e) {
            System.err.println("[moon_bn] Не удалось сохранить данные ХВ Хелпера: " + e);
        }
    }
}
