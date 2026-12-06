package com.moonbn.gui;

import com.moonbn.config.Config;
import com.moonbn.config.ConfigManager;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.Setting;
import com.moonbn.script.ScriptEngine;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** Moon Store: встроенный каталог тем, готовых скриптов и профилей. Ставится в один клик, всё работает без интернета. */
public class StoreScreen extends PageScreen {
    private record Entry(String kind, String title, String desc, String file, String content) {}

    private static final List<Entry> CATALOG = new ArrayList<>();

    static {
        for (int i = 0; i < Draw.THEME_NAMES.length; i++) {
            CATALOG.add(new Entry("theme", "Тема: " + Draw.THEME_NAMES[i], "Цвет меню и худов", String.valueOf(i + 1), ""));
        }
        CATALOG.add(new Entry("script", "Скрипт: лёгкий режим", "Команда .лайт включает самый лёгкий профиль оптимизации", "лайт-режим.mbs",
                "@name Лёгкий режим\n@description Команда .лайт включает оптимизацию FPS на профиле «Телефон»\n@category Оптимизация\n"
                        + "command лайт: enable fpsboost; set fpsboost.profile 4; msg Лёгкий режим включён\n"));
        CATALOG.add(new Entry("script", "Скрипт: переключатель визуала", "Клавиша V включает и выключает контур и ХП-ESP", "визуал-клавиша.mbs",
                "@name Переключатель визуала\n@description Клавиша V переключает Контур-ESP и ХП-ESP\n@category Визуал\n"
                        + "on key v: toggle outlineesp; toggle healthesp\n"));
        CATALOG.add(new Entry("script", "Скрипт: звук убийства", "При входе включает звук удара и звук убийства номер 3", "звук-убийства.mbs",
                "@name Звук убийства\n@description При входе включает звук удара и звук убийства\n@category Бой\n"
                        + "on join: enable hitsound; set hitsound.killsound 3\n"));
        CATALOG.add(new Entry("script", "Скрипт: напоминание", "Раз в 10 минут напоминает сделать перерыв (только тебе)", "напоминание.mbs",
                "@name Напоминание\n@description Раз в 10 минут пишет тебе в чат напоминание о перерыве\n@category Утилиты\n"
                        + "every 600s: msg Прошло 10 минут, можно сделать перерыв\n"));
        for (String[] r : ConfigManager.READY) {
            CATALOG.add(new Entry("profile", "Профиль: " + r[1], r[2], r[0], ""));
        }
    }

    public StoreScreen(Screen parent) {
        super(parent, "Moon Store");
    }

    @Override protected String heading() { return "Moon Store"; }

    @Override protected String hint() { return ""; }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (Entry e : CATALOG) items.add(new Item(e.title(), e.desc(), 0));
        return items;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        info.add("Каталог встроен в мод и работает без интернета: темы, готовые скрипты и профили. Скрипты после установки появятся в окне «Скрипты» выключенными, включи нужный там.");
        if (selected >= 0 && selected < CATALOG.size()) info.add(CATALOG.get(selected).desc());
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Установить", () -> {
            if (selected < 0 || selected >= CATALOG.size()) { fail("Выбери элемент"); return; }
            Entry e = CATALOG.get(selected);
            switch (e.kind()) {
                case "theme" -> {
                    Feature t = FeatureManager.get("theme");
                    if (t == null) { fail("Функция «Тема» не найдена"); return; }
                    for (Setting s : t.getSettings()) if (s.getId().equals("color") && s instanceof NumberSetting n) n.set(Integer.parseInt(e.file()));
                    Draw.setTheme(Integer.parseInt(e.file()));
                    Config.save();
                    ok("Тема применена");
                }
                case "script" -> {
                    String error = ScriptEngine.install(e.file(), e.content());
                    if (error == null) ok("Установлен, включи его в окне «Скрипты»"); else fail(error);
                }
                default -> {
                    ConfigManager.applyReady(e.file());
                    ok("Профиль применён");
                }
            }
        }));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}
