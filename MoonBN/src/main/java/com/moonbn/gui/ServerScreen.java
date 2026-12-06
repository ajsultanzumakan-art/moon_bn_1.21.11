package com.moonbn.gui;

import com.moonbn.config.ExtraData;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** История серверов: адрес, число входов, общее время и быстрое подключение. */
public class ServerScreen extends PageScreen {
    public ServerScreen(Screen parent) {
        super(parent, "История серверов");
    }

    @Override protected String heading() { return "История серверов"; }

    @Override protected String hint() { return "адрес сервера для добавления (пример: play.example.net)"; }

    private List<ExtraData.ServerRecord> sorted() {
        List<ExtraData.ServerRecord> list = new ArrayList<>(ExtraData.SERVERS);
        list.sort((a, b) -> Long.compare(b.lastJoin, a.lastJoin));
        return list;
    }

    private ExtraData.ServerRecord chosen() {
        List<ExtraData.ServerRecord> list = sorted();
        return selected >= 0 && selected < list.size() ? list.get(selected) : null;
    }

    private static String dur(long s) {
        return String.format("%d ч %02d мин", s / 3600, s / 60 % 60);
    }

    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (ExtraData.ServerRecord r : sorted()) {
            String last = r.lastJoin == 0 ? "ещё не заходил" : new SimpleDateFormat("dd.MM HH:mm").format(new Date(r.lastJoin));
            items.add(new Item(r.address, "Входов: " + r.joins + " · последний: " + last, 0));
        }
        return items;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        ExtraData.ServerRecord r = chosen();
        if (r == null) {
            info.add("Серверы записываются сами, когда ты на них заходишь. Можно добавить адрес вручную.");
            return info;
        }
        info.add(r.address);
        info.add("Входов: " + r.joins);
        info.add("Время на сервере: " + dur(r.seconds));
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Подключиться", () -> {
            ExtraData.ServerRecord r = chosen();
            if (r == null) { fail("Выбери сервер"); return; }
            if (client.world != null) { fail("Сначала выйди из мира"); return; }
            ServerAddress address = ServerAddress.parse(r.address);
            ConnectScreen.connect(this, client, address, new ServerInfo(r.address, r.address, ServerInfo.ServerType.OTHER), false, null);
        }));
        b.add(new Btn("Добавить", () -> {
            String a = text();
            if (a.isEmpty() || a.contains(" ")) { fail("Введи адрес без пробелов"); return; }
            for (ExtraData.ServerRecord r : ExtraData.SERVERS) if (r.address.equalsIgnoreCase(a)) { fail("Уже есть"); return; }
            ExtraData.ServerRecord r = new ExtraData.ServerRecord();
            r.address = a;
            ExtraData.SERVERS.add(r);
            ExtraData.save();
            ok("Добавлен");
            input = "";
        }));
        b.add(new Btn("Удалить", () -> {
            ExtraData.ServerRecord r = chosen();
            if (r == null) { fail("Выбери сервер"); return; }
            ExtraData.SERVERS.remove(r);
            ExtraData.save();
            selected = -1;
        }, true));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}
