package com.moonbn.config;

import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.Setting;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Готовые конфиги: набор включённых функций и настройки. Бинды предметов и друзья не трогаются. */
public final class Presets {
    public record Preset(String id, String title, String description) {}

    public static final List<Preset> ALL = List.of(
            new Preset("hvh", "ХвХ (основной)",
                    "Бой: КиллАура, Булава, Авто-кристалл, Авто-тотем, Авто-броня, Элитра-буст. Визуал: ESP, метки, карта, худы."),
            new Preset("crystal", "Кристаллы",
                    "Авто-кристалл, Авто-тотем, Авто-броня, ESP, метки и худы. Без КиллАуры и булавы."),
            new Preset("mace", "Булава и элитра",
                    "Булава-аура, Элитра-буст, Авто-тотем, Авто-броня, ESP, метки и худы."),
            new Preset("view", "Обзор",
                    "Без боевых функций: ESP, метки, мини-карта, худы, ватермарк, фулбрайт."),
            new Preset("min", "Минимум",
                    "Почти всё выключено: только друзья, уведомления, тема и Таргет худ."),
            new Preset("legit", "Legit",
                    "Базовый легит: авто-спринт, авто-еда, авто-инструмент, ESP, метки, худы, тема. Без боевых функций."),
            new Preset("legitpvp", "Legit PvP",
                    "Основной PvP-конфиг: КиллАура, AutoSwap, TargetHud, ESP, уведомления. Оптимизирован под мобильные устройства."),
            new Preset("legitvisual", "Legit Visuals",
                    "Контур, ХП-ESP, цель, шляпа, звук удара, следы. Визуальный акцент без влияния на FPS."),
            new Preset("legitlowfps", "Legit Low FPS",
                    "Оптимизирован для Snapdragon 685: убраны тяжелые визуалы, включена адаптивная оптимизация FPS, Low Particles, Low Fog."),
            new Preset("legitcustom", "Legit Custom",
                    "Пользовательский конфиг: настройте всё вручную. Включает все функции, но с возможностью отключить любые из них."),
            new Preset("pvp", "PvP",
                    "Полный PvP-конфиг: КиллАура, AutoCrystal, AutoTotem, AutoArmor, AutoSwap, AutoSprint, ESP, метки, худы."),
            new Preset("pvpadvanced", "PvP Advanced",
                    "Расширенный PvP: все боевые функции + SilentAim, AimAssist, Criticals, Velocity, HitSelect, AutoEat, AutoTool."),
            new Preset("pvpmobile", "PvP Mobile",
                    "PvP для мобильных: уменьшенные дальности, оптимизация визуалов, Low Particles, Low Fog, без тяжелых эффектов."),
            new Preset("pvpperformance", "PvP Performance",
                    "Максимальная производительность в PvP: Low FPS, минимальные визуалы, адаптивная оптимизация."),
            new Preset("pvphud", "PvP HUD",
                    "PvP с акцентом на HUD: CPS, KeyStrokes, SessionStats, ModuleList, TargetHud, PotionHud, ArmorHud."),
            new Preset("pve", "PvE",
                    "PvE-режим: авто-ферминг, авто-еда, авто-инструмент, крафт, ESP для мобов. Без боевых функций."),
            new Preset("pvesurvival", "PvE Survival",
                    "Выживание: авто-еда, авто-инструмент, броня, яркость, минимальные визуалы."),
            new Preset("pvefarming", "PvE Farming",
                    "Фарминг: авто-ферминг, авто-еда, авто-инструмент, ESP для блоков, мини-карта."),
            new Preset("pveexploration", "PvE Exploration",
                    "Исследование: ESP, мини-карта, ChunkBorders, OreEsp, Fullbright, Breadcrumbs."),
            new Preset("pveperformance", "PvE Performance",
                    "Максимальная производительность в PvE: Low FPS, минимальные визуалы."),
            new Preset("hvhvisuals", "HvH Visuals",
                    "HvH с визуалами: КиллАура, AutoCrystal, AutoTotem, ESP, метки, TargetHud, HitSound, Hitmarker."),
            new Preset("hvhperformance", "HvH Performance",
                    "Максимальная производительность в HvH: Low FPS, минимальные визуалы."),
            new Preset("hvhcustom", "HvH Custom",
                    "Пользовательский HvH: настройте всё вручную."),
            new Preset("visuals", "Visuals",
                    "Визуальные функции: ESP, метки, мини-карта, худы, ватермарк, фулбрайт, худы модулей."),
            new Preset("visualsminimal", "Visuals Minimal",
                    "Минималистичные визуалы: только ESP, метки, худы."),
            new Preset("visualsadvanced", "Visuals Advanced",
                    "Расширенные визуалы: ESP, метки, мини-карта, худы, ватермарк, фулбрайт, худы модулей, ChinaHat, Breadcrumbs."),
            new Preset("visualspurple", "Visuals Purple",
                    "Фирменные цвета Moon BN: фиолетовые акценты, стеклянные эффекты."),
            new Preset("visualsdark", "Visuals Dark",
                    "Тёмная тема: тёмный фон, минимальные акценты."),
            new Preset("visualsrgb", "Visuals RGB",
                    "RGB-эффекты: цветные акценты, анимированные цвета."),
            new Preset("visualsclean", "Visuals Clean",
                    "Чистый визуал: минимальные элементы, без лишнего."),
            new Preset("macepvp", "Mace PvP",
                    "Булава-аура, Элитра-буст, AutoTotem, AutoArmor, AutoSwap, AutoSprint, ESP, метки, худы."),
            new Preset("macevisuals", "Mace Visuals",
                    "Булава + визуалы: ChinaHat, Hitmarker, HitSound, Breadcrumbs."),
            new Preset("maceperformance", "Mace Performance",
                    "Максимальная производительность для булавы: Low FPS, минимальные визуалы."),
            new Preset("spearpvp", "Spear PvP",
                    "Копье-аура, AutoTotem, AutoArmor, AutoSwap, AutoSprint, ESP, метки, худы."),
            new Preset("spearvisuals", "Spear Visuals",
                    "Копье + визуалы: ChinaHat, Hitmarker, HitSound, Breadcrumbs."),
            new Preset("spearperformance", "Spear Performance",
                    "Максимальная производительность для копья: Low FPS, минимальные визуалы."),
            new Preset("crystalpvp", "Crystal PvP",
                    "Авто-кристалл, AutoTotem, AutoArmor, AutoSwap, AutoSprint, ESP, метки, худы."),
            new Preset("crystalvisuals", "Crystal Visuals",
                    "Кристаллы + визуалы: ChinaHat, Hitmarker, HitSound, Breadcrumbs."),
            new Preset("crystalhud", "Crystal HUD",
                    "Кристаллы с акцентом на HUD: CPS, KeyStrokes, SessionStats, ModuleList, TargetHud."),
            new Preset("crystalperformance", "Crystal Performance",
                    "Максимальная производительность для кристаллов: Low FPS, минимальные визуалы."),
            new Preset("fpsmax", "FPS MAX",
                    "Максимальный FPS: Ultra Performance, все визуалы отключены, адаптивная оптимизация."),
            new Preset("lowend", "LOW END",
                    "Для слабых устройств: Extreme Performance, минимальные визуалы, без тяжелых эффектов."),
            new Preset("mobile", "MOBILE",
                    "Мобильный профиль: Mobile Performance, оптимизированные визуалы, сенсорное управление."),
            new Preset("custom", "CUSTOM",
                    "Пользовательский конфиг: настройте всё вручную."),
            new Preset("default", "DEFAULT",
                    "Конфиг по умолчанию: базовые настройки."),
            new Preset("vanilla", "Vanilla Compatibility",
                    "Совместимость с ваниллой: все функции отключены, только базовые худы.")
    );

    /** Коды конфигов: 8 символов (латиница и цифры), регистр не важен. */
    public static final Map<String, String> CODES = new LinkedHashMap<>();

    static {
        CODES.put("MOON7X4K", "hvh");
        CODES.put("CRYS8M2P", "crystal");
        CODES.put("MACE3Q9L", "mace");
        CODES.put("VIEW2N9Q", "view");
        CODES.put("MINI5R3D", "min");
        CODES.put("LEGIT1A2B", "legit");
        CODES.put("LPVP3C4D", "legitpvp");
        CODES.put("LVIS5E6F", "legitvisual");
        CODES.put("LLFPS7G8H", "legitlowfps");
        CODES.put("LCUS9I0J", "legitcustom");
        CODES.put("PVP1K2L3", "pvp");
        CODES.put("PVPA4M5N6", "pvpadvanced");
        CODES.put("PVPM7O8P9", "pvpmobile");
        CODES.put("PVPP0Q1R2", "pvpperformance");
        CODES.put("PVPH3S4T5", "pvphud");
        CODES.put("PVE6U7V8W", "pve");
        CODES.put("PVES9X0Y1", "pvesurvival");
        CODES.put("PVEF2Z3A4", "pvefarming");
        CODES.put("PVEE5B6C7", "pveexploration");
        CODES.put("PVEP8D9E0", "pveperformance");
        CODES.put("HVIS1F2G3", "hvhvisuals");
        CODES.put("HVHP4H5I6", "hvhperformance");
        CODES.put("HVHC7J8K9", "hvhcustom");
        CODES.put("VISU0L1M2", "visuals");
        CODES.put("VISM3N4O5", "visualsminimal");
        CODES.put("VISA6P7Q8", "visualsadvanced");
        CODES.put("VISP9R0S1", "visualspurple");
        CODES.put("VISD2T3U4", "visualsdark");
        CODES.put("VISR5V6W7", "visualsrgb");
        CODES.put("VISC8X9Y0", "visualsclean");
        CODES.put("MACE1Z2A3", "macepvp");
        CODES.put("MACE4B5C6", "macevisuals");
        CODES.put("MACE7D8E9", "maceperformance");
        CODES.put("SPEA0F1G2", "spearpvp");
        CODES.put("SPEA3H4I5", "spearvisuals");
        CODES.put("SPEA6J7K8", "spearperformance");
        CODES.put("CRYP9L0M1", "crystalpvp");
        CODES.put("CRYV2N3O4", "crystalvisuals");
        CODES.put("CRYH5P6Q7", "crystalhud");
        CODES.put("CRYP8R9S0", "crystalperformance");
        CODES.put("FPSM1T2U3", "fpsmax");
        CODES.put("LOWE4V5W6", "lowend");
        CODES.put("MOBI7X8Y9", "mobile");
        CODES.put("CUST0Z1A2", "custom");
        CODES.put("DEFB3C4D5", "default");
        CODES.put("VANI6E7F8", "vanilla");
    }

    private Presets() {}

    /** Применяет конфиг по коду. Возвращает название конфига или null, если код неверный. */
    public static String applyCode(String code) {
        if (code == null) return null;
        String id = CODES.get(code.trim().toUpperCase(Locale.ROOT));
        if (id == null) return null;
        apply(id, true);
        for (Preset p : ALL) {
            if (p.id().equals(id)) return p.title();
        }
        return id;
    }

    private static Feature feature(String id) {
        return FeatureManager.get(id);
    }

    private static void bool(String featureId, String settingId, boolean value) {
        Feature f = feature(featureId);
        if (f == null) return;
        for (Setting s : f.getSettings()) {
            if (s instanceof BooleanSetting b && s.getId().equals(settingId)) b.set(value);
        }
    }

    private static void num(String featureId, String settingId, double value) {
        Feature f = feature(featureId);
        if (f == null) return;
        for (Setting s : f.getSettings()) {
            if (s instanceof NumberSetting n && s.getId().equals(settingId)) n.set(value);
        }
    }

    /**
     * Применяет готовый конфиг.
     * live = true: функции включаются по-настоящему (из меню); false: только выставляются флаги (первый запуск).
     */
    public static void apply(String id, boolean live) {
        // запоминаем назначенные клавиши функций
        Map<String, Integer> keys = new HashMap<>();
        for (Feature f : FeatureManager.all()) keys.put(f.getId(), f.getKey());

        // аккуратно выключаем всё, что работало (чтобы сработал onDisable), без всплывашек
        Feature notifications = feature("notifications");
        if (notifications != null) notifications.setEnabledSilently(false);
        if (live) {
            for (Feature f : FeatureManager.all()) {
                if (f.isEnabled()) f.setEnabled(false);
            }
        }

        FeatureManager.init();
        for (Feature f : FeatureManager.all()) {
            Integer key = keys.get(f.getId());
            if (key != null) f.setKey(key);
            f.setEnabledSilently(false);
        }

        List<String> enabled;
        switch (id) {
            case "legit" -> {
                enabled = List.of("friends", "autosprint", "autoeat", "autotool", "esp", "nametags", "minimap",
                        "watermark", "notifications", "theme", "targethud", "potionhud", "fullbright", "modulelist");
            }
            case "legitpvp" -> {
                enabled = List.of("friends", "killaura", "autoswap", "autototem", "autoarmor", "autosprint", "esp",
                        "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud", "potionhud", "minimap");
            }
            case "legitvisual" -> {
                enabled = List.of("friends", "outlineesp", "healthesp", "targetesp", "chinahat", "hitsound", "breadcrumbs",
                        "watermark", "notifications", "theme", "targethud");
            }
            case "legitlowfps" -> {
                enabled = List.of("friends", "fpsboost", "autosprint", "esp", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright");
                bool("fpsboost", "profile", 4);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
                bool("esp", "players", true);
            }
            case "legitcustom" -> {
                enabled = List.of("friends", "notifications", "theme", "targethud", "modulelist");
            }
            case "pvp" -> {
                enabled = List.of("friends", "killaura", "autocrystal", "autototem", "autoarmor", "autoswap",
                        "autosprint", "esp", "nametags", "hitmarker", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "minimap", "fullbright", "modulelist");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "pvpadvanced" -> {
                enabled = List.of("friends", "killaura", "silentaim", "aimassist", "criticals", "velocity", "hitselect",
                        "autocrystal", "autototem", "autoarmor", "autoswap", "autosprint", "autoeat", "autotool",
                        "esp", "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud", "potionhud",
                        "minimap", "fullbright", "modulelist");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "pvpmobile" -> {
                enabled = List.of("friends", "killaura", "autocrystal", "autototem", "autoarmor", "autoswap",
                        "autosprint", "esp", "nametags", "hitmarker", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "minimap");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
                bool("fpsboost", "profile", 4);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
            }
            case "pvpperformance" -> {
                enabled = List.of("friends", "killaura", "autocrystal", "autototem", "autoarmor", "autoswap",
                        "autosprint", "esp", "watermark", "notifications", "theme", "targethud", "potionhud");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
                bool("fpsboost", "profile", 1);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
                bool("esp", "players", true);
            }
            case "pvphud" -> {
                enabled = List.of("friends", "killaura", "autocrystal", "autototem", "autoarmor", "autoswap",
                        "autosprint", "esp", "nametags", "hitmarker", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "minimap", "fullbright", "modulelist", "cpsdisplay", "keystrokes",
                        "sessionstats", "armorhud");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "pve" -> {
                enabled = List.of("friends", "autoeat", "autotool", "autoarmor", "autosprint", "esp", "nametags",
                        "minimap", "watermark", "notifications", "theme", "targethud", "potionhud", "fullbright",
                        "modulelist");
            }
            case "pvesurvival" -> {
                enabled = List.of("friends", "autoeat", "autotool", "autoarmor", "autosprint", "esp", "nametags",
                        "watermark", "notifications", "theme", "targethud", "potionhud", "fullbright");
            }
            case "pvefarming" -> {
                enabled = List.of("friends", "autoeat", "autotool", "autoarmor", "autosprint", "esp", "nametags",
                        "minimap", "watermark", "notifications", "theme", "targethud", "potionhud", "fullbright",
                        "modulelist");
            }
            case "pveexploration" -> {
                enabled = List.of("friends", "autoeat", "autotool", "autoarmor", "autosprint", "esp", "nametags",
                        "minimap", "chunkborders", "oreesp", "fullbright", "watermark", "notifications", "theme",
                        "targethud", "potionhud");
            }
            case "pveperformance" -> {
                enabled = List.of("friends", "autoeat", "autotool", "autoarmor", "autosprint", "esp", "watermark",
                        "notifications", "theme", "targethud", "potionhud");
                bool("fpsboost", "profile", 1);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
            }
            case "hvh" -> {
                enabled = List.of("friends", "killaura", "maceaura", "autocrystal", "autototem", "autoarmor",
                        "elytraboost", "autosprint", "esp", "nametags", "hitmarker", "watermark", "notifications",
                        "theme", "targethud", "potionhud", "minimap", "fullbright", "modulelist");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("maceaura", "air", true);
                bool("elytraboost", "inventory", true);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "hvhvisuals" -> {
                enabled = List.of("friends", "killaura", "maceaura", "autocrystal", "autototem", "autoarmor",
                        "elytraboost", "autosprint", "esp", "nametags", "hitmarker", "watermark", "notifications",
                        "theme", "targethud", "potionhud", "minimap", "fullbright", "modulelist", "chinahat",
                        "hitsound", "breadcrumbs", "skeletonesp", "outlineesp", "healthesp");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("maceaura", "air", true);
                bool("elytraboost", "inventory", true);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "hvhperformance" -> {
                enabled = List.of("friends", "killaura", "maceaura", "autocrystal", "autototem", "autoarmor",
                        "elytraboost", "autosprint", "esp", "watermark", "notifications", "theme", "targethud",
                        "potionhud");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("maceaura", "air", true);
                bool("elytraboost", "inventory", true);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
                bool("fpsboost", "profile", 1);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
                bool("esp", "players", true);
            }
            case "hvhcustom" -> {
                enabled = List.of("friends", "notifications", "theme", "targethud", "modulelist");
            }
            case "visuals" -> {
                enabled = List.of("friends", "esp", "nametags", "minimap", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright", "modulelist");
            }
            case "visualsminimal" -> {
                enabled = List.of("friends", "esp", "nametags", "watermark", "notifications", "theme", "targethud");
            }
            case "visualsadvanced" -> {
                enabled = List.of("friends", "esp", "nametags", "minimap", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright", "modulelist", "chinahat", "breadcrumbs",
                        "skeletonesp", "outlineesp", "healthesp");
            }
            case "visualspurple" -> {
                enabled = List.of("friends", "esp", "nametags", "minimap", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright", "modulelist", "chinahat", "breadcrumbs");
                bool("theme", "accent", 1); // Purple theme
            }
            case "visualsdark" -> {
                enabled = List.of("friends", "esp", "nametags", "minimap", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright", "modulelist", "chinahat", "breadcrumbs");
                bool("theme", "accent", 2); // Dark theme
            }
            case "visualsrgb" -> {
                enabled = List.of("friends", "esp", "nametags", "minimap", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright", "modulelist", "chinahat", "breadcrumbs");
                bool("theme", "accent", 3); // RGB theme
            }
            case "visualsclean" -> {
                enabled = List.of("friends", "esp", "nametags", "watermark", "notifications", "theme", "targethud");
            }
            case "macepvp" -> {
                enabled = List.of("friends", "maceaura", "elytraboost", "autototem", "autoarmor", "autoswap",
                        "autosprint", "esp", "nametags", "hitmarker", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "minimap");
                bool("maceaura", "air", true);
                bool("maceaura", "lowesthp", true);
                bool("elytraboost", "inventory", true);
                bool("autototem", "health", 0);
            }
            case "macevisuals" -> {
                enabled = List.of("friends", "maceaura", "elytraboost", "autototem", "autoarmor", "autoswap",
                        "autosprint", "esp", "nametags", "hitmarker", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "minimap", "chinahat", "hitsound", "breadcrumbs");
                bool("maceaura", "air", true);
                bool("maceaura", "lowesthp", true);
                bool("elytraboost", "inventory", true);
                bool("autototem", "health", 0);
            }
            case "maceperformance" -> {
                enabled = List.of("friends", "maceaura", "elytraboost", "autototem", "autoarmor", "autoswap",
                        "autosprint", "esp", "watermark", "notifications", "theme", "targethud", "potionhud");
                bool("maceaura", "air", true);
                bool("maceaura", "lowesthp", true);
                bool("elytraboost", "inventory", true);
                bool("autototem", "health", 0);
                bool("fpsboost", "profile", 1);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
            }
            case "spearpvp" -> {
                enabled = List.of("friends", "killaura", "autototem", "autoarmor", "autoswap", "autosprint",
                        "esp", "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud",
                        "potionhud", "minimap");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autototem", "health", 0);
            }
            case "spearvisuals" -> {
                enabled = List.of("friends", "killaura", "autototem", "autoarmor", "autoswap", "autosprint",
                        "esp", "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud",
                        "potionhud", "minimap", "chinahat", "hitsound", "breadcrumbs");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autototem", "health", 0);
            }
            case "spearperformance" -> {
                enabled = List.of("friends", "killaura", "autototem", "autoarmor", "autoswap", "autosprint",
                        "esp", "watermark", "notifications", "theme", "targethud", "potionhud");
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("autototem", "health", 0);
                bool("fpsboost", "profile", 1);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
            }
            case "crystalpvp" -> {
                enabled = List.of("friends", "autocrystal", "autototem", "autoarmor", "autoswap", "autosprint",
                        "esp", "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud",
                        "potionhud", "minimap");
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "crystalvisuals" -> {
                enabled = List.of("friends", "autocrystal", "autototem", "autoarmor", "autoswap", "autosprint",
                        "esp", "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud",
                        "potionhud", "minimap", "chinahat", "hitsound", "breadcrumbs");
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "crystalhud" -> {
                enabled = List.of("friends", "autocrystal", "autototem", "autoarmor", "autoswap", "autosprint",
                        "esp", "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud",
                        "potionhud", "minimap", "cpsdisplay", "keystrokes", "sessionstats", "armorhud");
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
            }
            case "crystalperformance" -> {
                enabled = List.of("friends", "autocrystal", "autototem", "autoarmor", "autoswap", "autosprint",
                        "esp", "watermark", "notifications", "theme", "targethud", "potionhud");
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("autototem", "health", 0);
                bool("fpsboost", "profile", 1);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
            }
            case "fpsmax" -> {
                enabled = List.of("friends", "fpsboost", "autosprint", "watermark", "notifications", "theme",
                        "targethud", "potionhud");
                bool("fpsboost", "profile", 1);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
                bool("esp", "players", true);
            }
            case "lowend" -> {
                enabled = List.of("friends", "fpsboost", "autosprint", "watermark", "notifications", "theme",
                        "targethud", "potionhud");
                bool("fpsboost", "profile", 2);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
                bool("esp", "players", true);
            }
            case "mobile" -> {
                enabled = List.of("friends", "fpsboost", "autosprint", "esp", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright");
                bool("fpsboost", "profile", 3);
                bool("fpsboost", "adaptive", true);
                bool("esp", "outlineesp", false);
                bool("esp", "healthesp", false);
                bool("esp", "players", true);
            }
            case "custom" -> {
                enabled = List.of("friends", "notifications", "theme", "targethud", "modulelist");
            }
            case "default" -> {
                enabled = List.of("friends", "notifications", "theme", "targethud", "modulelist");
            }
            case "vanilla" -> {
                enabled = List.of("friends", "notifications", "theme");
            }
            default -> {
                enabled = List.of("friends", "notifications", "theme", "targethud", "modulelist");
            }
        }

        // ESP и карта: одинаково во всех конфигах
        bool("esp", "players", true);
        bool("esp", "chests", true);
        bool("esp", "ender", true);
        bool("esp", "shulkers", true);
        num("minimap", "radius", 24);
        num("minimap", "size", 100);

        for (String featureId : enabled) {
            Feature f = feature(featureId);
            if (f == null) continue;
            if (live) f.setEnabled(true);
            else f.setEnabledSilently(true);
        }
        Config.save();
    }
}