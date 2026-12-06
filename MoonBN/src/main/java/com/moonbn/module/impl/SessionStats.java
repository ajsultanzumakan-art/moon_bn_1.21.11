package com.moonbn.module.impl;

import com.moonbn.config.ExtraData;
import com.moonbn.gui.Draw;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Статистика: время сессии, общее время игры (сохраняется), удары и пройденное расстояние за сессию. */
public class SessionStats extends Feature {
    private static long sessionTicks;
    private static int hits;
    private static double distance;
    private static double lastX, lastZ;
    private static boolean hasLast;
    private static int saveTimer;

    private final NumberSetting x = number("x", "Положение по горизонтали", 6, 0, 2000, 1);
    private final NumberSetting y = number("y", "Положение по вертикали", 220, 0, 1200, 1);
    private final NumberSetting scale = number("scale", "Размер", 1.0, 0.6, 2.5, 0.1);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (процентов)", 70, 0, 100, 5);
    private final BooleanSetting total = bool("total", "Показывать общее время игры", true);
    private final BooleanSetting hitsRow = bool("hits", "Показывать удары", true);
    private final BooleanSetting dist = bool("distance", "Показывать пройденное расстояние", true);

    private int bx, by, bw, bh;
    private boolean has;

    public SessionStats() {
        super("sessionstats", "Session Stats",
                "Время текущей сессии, общее время игры (хранится в config/moon_bn_extra.json), число ударов и пройденные блоки. "
                        + "Перетаскивается во вкладке «Перемещение».", Category.VISUAL);
    }

    /** Вызывается каждый тик из MoonBn, даже если HUD выключен: общее время игры считается всегда. */
    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            hasLast = false;
            return;
        }
        sessionTicks++;
        if (sessionTicks % 20 == 0) ExtraData.totalSeconds++;
        if (++saveTimer >= 2400) {
            saveTimer = 0;
            ExtraData.save();
        }
        if (hasLast) {
            double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < 10) distance += d; // телепорты не считаем
        }
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();
        hasLast = true;
    }

    public static int hits() {
        return hits;
    }

    public static int blocks() {
        return (int) distance;
    }

    public static void onHit() {
        hits++;
    }

    public static void reset() {
        sessionTicks = 0;
        hits = 0;
        distance = 0;
        hasLast = false;
    }

    private static String time(long seconds) {
        long h = seconds / 3600, m = seconds / 60 % 60, s = seconds % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
    }

    @Override public boolean isMovable() { return true; }
    @Override public int[] getHudBounds() { return has ? new int[]{bx, by, bw, bh} : null; }
    @Override public void moveBy(int dx, int dy) { x.set(x.get() + dx); y.set(y.get() + dy); }

    @Override
    public void onHud(DrawContext ctx) {
        has = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        java.util.List<String> rows = new java.util.ArrayList<>();
        rows.add("Сессия: " + time(sessionTicks / 20));
        if (total.get()) rows.add("Всего: " + time(ExtraData.totalSeconds));
        if (hitsRow.get()) rows.add("Удары: " + hits);
        if (dist.get()) rows.add("Пройдено: " + (int) distance + " бл.");
        int w = 0;
        for (String r : rows) w = Math.max(w, mc.textRenderer.getWidth(r));
        w += 14;
        int h = rows.size() * 11 + 8;
        float s = (float) scale.get();
        Hw.begin(ctx, x.getInt(), y.getInt(), s);
        Draw.rounded(ctx, 0, 0, w, h, 5, Hw.background(opacity.getInt()));
        for (int i = 0; i < rows.size(); i++) ctx.drawTextWithShadow(mc.textRenderer, rows.get(i), 7, 5 + i * 11, 0xFFFFFFFF);
        Hw.end(ctx);
        bx = x.getInt(); by = y.getInt(); bw = (int) (w * s); bh = (int) (h * s);
        has = true;
    }
}
