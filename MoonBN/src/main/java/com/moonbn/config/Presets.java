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
                    "Почти всё выключено: только друзья, уведомления, тема и Таргет худ.")
    );

    /** Коды конфигов: 8 символов (латиница и цифры), регистр не важен. */
    public static final Map<String, String> CODES = new LinkedHashMap<>();

    static {
        CODES.put("MOON7X4K", "hvh");
        CODES.put("CRYS8M2P", "crystal");
        CODES.put("MACE3Q9L", "mace");
        CODES.put("VIEW2N9Q", "view");
        CODES.put("MINI5R3D", "min");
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
            case "view" -> {
                enabled = List.of("friends", "esp", "nametags", "minimap", "watermark", "notifications", "theme",
                        "targethud", "potionhud", "fullbright", "modulelist");
            }
            case "crystal" -> {
                enabled = List.of("friends", "autocrystal", "autototem", "autoarmor", "autosprint", "esp", "nametags",
                        "hitmarker", "watermark", "notifications", "theme", "targethud", "potionhud", "minimap");
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                num("autototem", "health", 0);
            }
            case "mace" -> {
                enabled = List.of("friends", "maceaura", "elytraboost", "autototem", "autoarmor", "autosprint", "esp",
                        "nametags", "hitmarker", "watermark", "notifications", "theme", "targethud", "potionhud", "minimap");
                bool("maceaura", "air", true);
                bool("maceaura", "lowesthp", true);
                bool("elytraboost", "inventory", true);
                num("autototem", "health", 0);
            }
            case "min" -> {
                enabled = List.of("friends", "notifications", "theme", "targethud");
            }
            default -> {
                enabled = List.of("killaura", "friends", "autototem", "autoarmor", "elytraboost", "autosprint",
                        "maceaura", "autocrystal", "esp", "nametags", "hitmarker", "watermark", "notifications",
                        "theme", "minimap", "targethud", "potionhud", "fullbright", "modulelist");
                // настройки боя
                bool("killaura", "lowesthp", true);
                bool("killaura", "camera", false);
                num("killaura", "range", 3.0);
                bool("maceaura", "air", true);
                num("autototem", "health", 0);
                bool("autocrystal", "needenemy", false);
                bool("autocrystal", "onplaced", true);
                bool("autocrystal", "search", true);
                bool("autoarmor", "elytra", true);
                bool("elytraboost", "inventory", true);
                bool("hitmarker", "sound", true);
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
