package com.moonbn.gui;

import com.moonbn.script.ScriptEngine;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * Окно скриптов. Один и тот же движок в трёх видах: «Скрипты» (все), «Макросы» (правила с клавишей) и «Команды»
 * (свои команды и алиасы, вызываются как .имя в чате).
 */
public class ScriptScreen extends PageScreen {
    public enum Kind { SCRIPTS, MACROS, COMMANDS }

    private final Kind kind;

    public ScriptScreen(Screen parent) {
        this(parent, Kind.SCRIPTS);
    }

    public ScriptScreen(Screen parent, Kind kind) {
        super(parent, "Скрипты");
        this.kind = kind;
        ScriptEngine.reload();
    }

    @Override
    protected String heading() {
        return switch (kind) {
            case MACROS -> "Макросы";
            case COMMANDS -> "Свои команды";
            default -> "Скрипты";
        };
    }

    @Override
    protected String hint() {
        return switch (kind) {
            case MACROS -> "создать: КЛАВИША действия через ;   пример: g say /home; msg готово";
            case COMMANDS -> "создать: имя = действия через ;   пример: фпс = enable fpsboost; set fpsboost.profile 4";
            default -> "имя нового скрипта, или строка правила для выбранного (on join: say привет)";
        };
    }

    private List<ScriptEngine.Script> shown() {
        List<ScriptEngine.Script> list = new ArrayList<>();
        for (ScriptEngine.Script s : ScriptEngine.SCRIPTS) {
            boolean macro = s.file.startsWith("macro_");
            boolean cmd = s.file.startsWith("cmd_");
            switch (kind) {
                case MACROS -> { if (macro) list.add(s); }
                case COMMANDS -> { if (cmd) list.add(s); }
                default -> { if (!macro && !cmd) list.add(s); }
            }
        }
        return list;
    }

    private ScriptEngine.Script current() {
        List<ScriptEngine.Script> list = shown();
        return selected >= 0 && selected < list.size() ? list.get(selected) : null;
    }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (ScriptEngine.Script s : shown()) {
            int color = !s.errors.isEmpty() ? 0xFFFF5566 : (s.enabled ? 0xFF55FF77 : 0);
            items.add(new Item(s.name, (s.enabled ? "Включён" : "Выключен") + " · " + s.category
                    + (s.errors.isEmpty() ? "" : " · ошибок: " + s.errors.size()), color));
        }
        return items;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        ScriptEngine.Script s = current();
        if (s == null) {
            info.add("Папка: config/moon_bn_scripts (файлы .mbs, можно править и в блокноте, потом «Перезагрузить»).");
            if (kind == Kind.SCRIPTS) {
                info.add("Правила: on join, on chat слово, every 60s, on key R, command имя. Действия через «;»: say, msg, toggle, enable, disable, set функция.настройка значение, wait 2s, sound N, run .команда.");
            } else if (kind == Kind.MACROS) {
                info.add("Макрос это правило «on key КЛАВИША». Не срабатывает, пока открыт экран или чат.");
            } else {
                info.add("Команда запускается как .имя в чате. Например команда «фпс» запустится как .фпс");
            }
            return info;
        }
        info.add(s.description.isEmpty() ? "Без описания" : s.description);
        for (String err : s.errors) info.add("! " + err);
        info.add("Строки:");
        for (String line : s.lines) info.add(line);
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Вкл / выкл", () -> {
            ScriptEngine.Script s = current();
            if (s == null) { fail("Выбери скрипт"); return; }
            ScriptEngine.setEnabled(s, !s.enabled);
            ok(s.enabled ? "Включён" : "Выключен");
        }));
        b.add(new Btn("Перезагрузить", () -> { ScriptEngine.reload(); ok("Скрипты перечитаны"); }));
        b.add(new Btn("Создать", () -> create()));
        if (kind == Kind.SCRIPTS) {
            b.add(new Btn("+ строка", () -> {
                ScriptEngine.Script s = current();
                if (s == null) { fail("Выбери скрипт"); return; }
                if (text().isEmpty()) { fail("Введи строку правила"); return; }
                String error = ScriptEngine.appendLine(s, text());
                if (error == null) { ok("Строка добавлена"); input = ""; } else fail(error);
            }));
            b.add(new Btn("- строка", () -> {
                ScriptEngine.Script s = current();
                if (s == null) { fail("Выбери скрипт"); return; }
                String error = ScriptEngine.removeLastLine(s);
                if (error == null) ok("Последняя строка удалена"); else fail(error);
            }));
        }
        b.add(new Btn("Удалить", () -> {
            ScriptEngine.Script s = current();
            if (s == null) { fail("Выбери скрипт"); return; }
            String error = ScriptEngine.delete(s);
            selected = -1;
            if (error == null) ok("Удалён"); else fail(error);
        }, true));
        b.add(new Btn("Назад", this::back));
        return b;
    }

    private void create() {
        String t = text();
        if (t.isEmpty()) { fail("Введи данные для создания"); return; }
        String error;
        switch (kind) {
            case MACROS -> {
                String[] p = t.split("\\s+", 2);
                if (p.length < 2) { fail("Формат: КЛАВИША действия"); return; }
                error = ScriptEngine.create("macro_" + p[0], "Макросы", "on key " + p[0] + ": " + p[1]);
            }
            case COMMANDS -> {
                int eq = t.indexOf('=');
                if (eq < 1) { fail("Формат: имя = действия"); return; }
                String name = t.substring(0, eq).trim();
                error = ScriptEngine.create("cmd_" + name, "Команды", "command " + name + ": " + t.substring(eq + 1).trim());
            }
            default -> error = ScriptEngine.create(t, "Общее", null);
        }
        if (error == null) { ok("Создан"); input = ""; } else fail(error);
    }
}
