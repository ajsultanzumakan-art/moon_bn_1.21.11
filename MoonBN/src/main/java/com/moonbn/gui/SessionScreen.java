package com.moonbn.gui;

import com.moonbn.config.ExtraData;
import net.minecraft.client.gui.screen.Screen;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** История сессий: когда играл, где, сколько и что сделал. Общее время игры и число сессий. */
public class SessionScreen extends PageScreen {
    public SessionScreen(Screen parent) {
        super(parent, "Сессии");
    }

    @Override protected String heading() { return "Сессии"; }

    @Override protected String hint() { return ""; }

    private static String dur(long s) {
        return String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        SimpleDateFormat f = new SimpleDateFormat("dd.MM HH:mm");
        for (ExtraData.SessionRecord s : ExtraData.SESSIONS) {
            items.add(new Item(f.format(new Date(s.start)) + " · " + s.server,
                    dur(s.seconds) + " · ударов " + s.hits + " · пройдено " + s.blocks + " бл.", 0));
        }
        return items;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        info.add("Общее время игры: " + dur(ExtraData.totalSeconds));
        info.add("Записанных сессий: " + ExtraData.SESSIONS.size() + " (последние 100, короче 10 секунд не пишутся)");
        long sum = 0;
        int hits = 0;
        for (ExtraData.SessionRecord s : ExtraData.SESSIONS) { sum += s.seconds; hits += s.hits; }
        if (!ExtraData.SESSIONS.isEmpty()) {
            info.add("Средняя сессия: " + dur(sum / ExtraData.SESSIONS.size()));
            info.add("Ударов всего: " + hits);
        }
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Очистить", () -> {
            ExtraData.SESSIONS.clear();
            ExtraData.save();
            ok("История очищена");
        }, true));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}
