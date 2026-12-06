package com.moonbn.gui;

import com.moonbn.config.Config;
import com.moonbn.config.ConfigManager;
import com.moonbn.config.ExtraData;
import com.moonbn.module.impl.ConfigAuto;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** Config Manager 3.0: готовые профили, свои конфиги, копирование, импорт и экспорт через буфер, привязка к серверу. */
public class ConfigScreen extends PageScreen {
    private static final String[] SCOPES = {"все", "худ", "хв"};
    private static final String[] SCOPE_TITLES = {"Всё", "Только HUD", "Только ХВ"};
    private int scopeIndex;

    public ConfigScreen(Screen parent) {
        super(parent, "Конфиги");
    }

    @Override protected String heading() { return "Конфиги 3.0"; }

    @Override protected String hint() { return "имя конфига (для сохранить, копировать, переименовать, импорт)"; }

    private int ready() {
        return ConfigManager.READY.length;
    }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (String[] r : ConfigManager.READY) items.add(new Item("[Готовый] " + r[1], r[2], Draw.ACCENT));
        for (String name : ConfigManager.list()) {
            String bound = "";
            for (var e : ExtraData.SERVER_CONFIGS.entrySet()) if (e.getValue().equals(name)) bound += " · сервер " + e.getKey();
            items.add(new Item(name, "Свой конфиг" + bound, 0));
        }
        return items;
    }

    private String chosenName() {
        int i = selected - ready();
        List<String> names = ConfigManager.list();
        return i >= 0 && i < names.size() ? names.get(i) : null;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        info.add("Часть для сохранения: " + SCOPE_TITLES[scopeIndex] + " (кнопка «Часть»).");
        info.add("Сервер сейчас: " + (ConfigAuto.currentServer().isEmpty() ? "не подключён (можно ввести адрес в поле и нажать «К серверу»)" : ConfigAuto.currentServer()));
        if (selected >= 0 && selected < ready()) {
            info.add(ConfigManager.READY[selected][2]);
        } else if (chosenName() != null) {
            info.addAll(ConfigManager.preview(chosenName()));
        }
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Применить", () -> {
            if (selected < 0) { fail("Выбери конфиг"); return; }
            try {
                if (selected < ready()) {
                    ConfigManager.applyReady(ConfigManager.READY[selected][0]);
                    ok("Профиль применён");
                } else {
                    ConfigManager.load(chosenName());
                    ok("Загружен: " + chosenName());
                }
            } catch (Exception e) {
                fail("Ошибка: " + e.getMessage());
            }
        }));
        b.add(new Btn("Часть: " + SCOPE_TITLES[scopeIndex], () -> scopeIndex = (scopeIndex + 1) % SCOPES.length));
        b.add(new Btn("Сохранить", () -> {
            String name = ConfigManager.clean(text());
            if (name.isEmpty()) { fail("Введи имя конфига"); return; }
            try {
                Config.save();
                ConfigManager.save(name, SCOPES[scopeIndex]);
                ok("Сохранён: " + name);
                input = "";
            } catch (Exception e) {
                fail("Ошибка: " + e.getMessage());
            }
        }));
        b.add(new Btn("Копировать", () -> {
            if (chosenName() == null) { fail("Выбери свой конфиг"); return; }
            try {
                if (ConfigManager.copy(chosenName(), text())) { ok("Скопирован"); input = ""; } else fail("Имя занято или пусто");
            } catch (Exception e) { fail("Ошибка: " + e.getMessage()); }
        }));
        b.add(new Btn("Переименовать", () -> {
            if (chosenName() == null) { fail("Выбери свой конфиг"); return; }
            try {
                if (ConfigManager.rename(chosenName(), ConfigManager.clean(text()))) { ok("Переименован"); input = ""; } else fail("Имя занято или пусто");
            } catch (Exception e) { fail("Ошибка: " + e.getMessage()); }
        }));
        b.add(new Btn("Экспорт", () -> {
            if (chosenName() == null) { fail("Выбери свой конфиг"); return; }
            try {
                client.keyboard.setClipboard(ConfigManager.json(chosenName()));
                ok("Конфиг в буфере обмена");
            } catch (Exception e) { fail("Ошибка: " + e.getMessage()); }
        }));
        b.add(new Btn("Импорт", () -> {
            String name = ConfigManager.clean(text());
            if (name.isEmpty()) { fail("Введи имя для импортируемого конфига"); return; }
            try {
                ConfigManager.importText(name, client.keyboard.getClipboard());
                ok("Импортирован из буфера: " + name);
                input = "";
            } catch (Exception e) { fail("В буфере нет корректного конфига"); }
        }));
        b.add(new Btn("К серверу", () -> {
            if (chosenName() == null) { fail("Выбери свой конфиг"); return; }
            String server = text().isEmpty() ? ConfigAuto.currentServer() : text().toLowerCase();
            if (server.isEmpty()) { fail("Подключись к серверу или введи адрес в поле"); return; }
            ExtraData.SERVER_CONFIGS.put(server, chosenName());
            ExtraData.save();
            ok("Конфиг привязан к " + server);
            input = "";
        }));
        b.add(new Btn("Отвязать", () -> {
            if (chosenName() == null) { fail("Выбери свой конфиг"); return; }
            ExtraData.SERVER_CONFIGS.values().removeIf(v -> v.equals(chosenName()));
            ExtraData.save();
            ok("Привязки сняты");
        }));
        b.add(new Btn("Удалить", () -> {
            if (chosenName() == null) { fail("Выбери свой конфиг"); return; }
            try {
                ConfigManager.delete(chosenName());
                selected = -1;
                ok("Удалён");
            } catch (Exception e) { fail("Ошибка: " + e.getMessage()); }
        }, true));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}
