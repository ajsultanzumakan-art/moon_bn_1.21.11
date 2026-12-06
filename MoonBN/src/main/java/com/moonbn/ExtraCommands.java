package com.moonbn;

import com.moonbn.config.ExtraData;
import com.moonbn.hw.Hw;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.Locale;

/** Команды утилит: .gg, .автокоманда, .автосообщение. */
final class ExtraCommands {
    private ExtraCommands() {}

    private static String rest(String[] parts, int from) {
        return from >= parts.length ? "" : String.join(" ", java.util.Arrays.copyOfRange(parts, from, parts.length)).trim();
    }

    private static void list(String title, List<String> items) {
        if (items.isEmpty()) {
            Hw.alert(title + ": пусто", Formatting.GRAY, false);
            return;
        }
        for (int i = 0; i < items.size(); i++) Hw.alert(title + " " + (i + 1) + ": " + items.get(i), Formatting.GRAY, false);
    }

    static void gg(String[] parts) {
        String sub = parts.length >= 2 ? parts[1].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "слово", "word" -> {
                String w = rest(parts, 2);
                if (w.isEmpty()) { Hw.alert("Пример: .gg слово победил", Formatting.RED, false); return; }
                ExtraData.GG_WORDS.add(w);
                ExtraData.save();
                Hw.alert("Слово-триггер добавлено: " + w, Formatting.GREEN, false);
            }
            case "текст", "сообщение", "message" -> {
                String t = rest(parts, 2);
                if (t.isEmpty()) { Hw.alert("Пример: .gg текст gg ez", Formatting.RED, false); return; }
                ExtraData.ggMessage = t;
                ExtraData.save();
                Hw.alert("Сообщение АвтоГГ: " + t, Formatting.GREEN, false);
            }
            case "список", "list" -> {
                Hw.alert("Сообщение: " + ExtraData.ggMessage, Formatting.GRAY, false);
                list("Триггер", ExtraData.GG_WORDS);
            }
            case "очистить", "clear" -> {
                ExtraData.GG_WORDS.clear();
                ExtraData.save();
                Hw.alert("Триггеры очищены", Formatting.YELLOW, false);
            }
            default -> Hw.alert("АвтоГГ: .gg слово ТЕКСТ, .gg текст СООБЩЕНИЕ, .gg список, .gg очистить", Formatting.AQUA, false);
        }
    }

    private static void simple(String[] parts, List<String> store, String name, String example) {
        String sub = parts.length >= 2 ? parts[1].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "добавить", "add" -> {
                String t = rest(parts, 2);
                if (t.isEmpty()) { Hw.alert("Пример: " + example, Formatting.RED, false); return; }
                store.add(t);
                ExtraData.save();
                Hw.alert("Добавлено: " + t, Formatting.GREEN, false);
            }
            case "удалить", "remove" -> {
                try {
                    int i = Integer.parseInt(rest(parts, 2)) - 1;
                    String removed = store.remove(i);
                    ExtraData.save();
                    Hw.alert("Удалено: " + removed, Formatting.YELLOW, false);
                } catch (Exception e) {
                    Hw.alert("Укажи номер из списка: .команда удалить 1", Formatting.RED, false);
                }
            }
            case "список", "list" -> list(name, store);
            case "очистить", "clear" -> {
                store.clear();
                ExtraData.save();
                Hw.alert("Список очищен", Formatting.YELLOW, false);
            }
            default -> Hw.alert(name + ": добавить, удалить НОМЕР, список, очистить", Formatting.AQUA, false);
        }
    }

    static void autoCommand(String[] parts) {
        simple(parts, ExtraData.JOIN_COMMANDS, "Команда", ".автокоманда добавить /home");
    }

    static void autoMessage(String[] parts) {
        simple(parts, ExtraData.AUTO_MESSAGES, "Сообщение", ".автосообщение добавить Куплю алмазы");
    }
}
