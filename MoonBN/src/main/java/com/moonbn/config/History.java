package com.moonbn.config;

import com.moonbn.module.impl.SessionStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

/** История серверов и сессий: запись при входе и при выходе. */
public final class History {
    private static ExtraData.SessionRecord live;
    private static ExtraData.ServerRecord liveServer;

    private History() {}

    public static String serverName() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ServerInfo info = mc.getCurrentServerEntry();
        if (info != null) return info.address;
        return mc.isInSingleplayer() ? "Одиночная игра" : "Неизвестно";
    }

    public static void onJoin() {
        finish();
        String name = serverName();
        live = new ExtraData.SessionRecord();
        live.server = name;
        live.start = System.currentTimeMillis();
        liveServer = null;
        if (!name.equals("Одиночная игра") && !name.equals("Неизвестно")) {
            for (ExtraData.ServerRecord r : ExtraData.SERVERS) if (r.address.equalsIgnoreCase(name)) liveServer = r;
            if (liveServer == null) {
                liveServer = new ExtraData.ServerRecord();
                liveServer.address = name;
                ExtraData.SERVERS.add(liveServer);
            }
            liveServer.joins++;
            liveServer.lastJoin = live.start;
        }
    }

    /** Закрывает текущую сессию и сохраняет. */
    public static void finish() {
        if (live == null) return;
        live.seconds = Math.max(0, (System.currentTimeMillis() - live.start) / 1000);
        live.hits = SessionStats.hits();
        live.blocks = SessionStats.blocks();
        if (live.seconds >= 10) {
            ExtraData.SESSIONS.add(0, live);
            while (ExtraData.SESSIONS.size() > 100) ExtraData.SESSIONS.remove(ExtraData.SESSIONS.size() - 1);
            if (liveServer != null) liveServer.seconds += live.seconds;
        }
        live = null;
        liveServer = null;
        ExtraData.save();
    }
}
