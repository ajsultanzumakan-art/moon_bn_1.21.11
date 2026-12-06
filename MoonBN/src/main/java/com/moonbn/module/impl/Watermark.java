package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** Плашка с названием, FPS, пингом и координатами. */
public class Watermark extends Feature {
    private final BooleanSetting fps = bool("fps", "Показывать FPS", true);
    private final BooleanSetting ping = bool("ping", "Показывать пинг", true);
    private final BooleanSetting coords = bool("coords", "Показывать координаты", true);
    private final NumberSetting offsetX = number("x", "Смещение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Смещение по вертикали", 4, 0, 600, 1);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public Watermark() {
        super("watermark", "Watermark",
                "Плашка «moon_bn» с FPS, пингом и координатами. Двигается во вкладке «Перемещение».",
                Category.VISUAL);
    }

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return hasBounds ? new int[]{bx, by, bw, bh} : null;
    }

    @Override
    public void moveBy(int dx, int dy) {
        offsetX.set(offsetX.get() + dx);
        offsetY.set(offsetY.get() + dy);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        StringBuilder sb = new StringBuilder();
        if (fps.get()) sb.append(" | ").append(mc.getCurrentFps()).append(" FPS");
        if (ping.get() && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) sb.append(" | ").append(entry.getLatency()).append(" мс");
        }
        if (coords.get()) {
            sb.append(" | ").append((int) mc.player.getX()).append(' ')
                    .append((int) mc.player.getY()).append(' ')
                    .append((int) mc.player.getZ());
        }

        String name = "moon_bn";
        String rest = sb.toString();
        int w = 12 + mc.textRenderer.getWidth(name) + mc.textRenderer.getWidth(rest);
        int h = 18;
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Draw.rounded(ctx, x, y, w, h, 5, 0xD0121218);
        Draw.rounded(ctx, x, y + 3, 2, h - 6, 1, Draw.ACCENT);
        ctx.drawTextWithShadow(mc.textRenderer, name, x + 8, y + 5, Draw.ACCENT_TEXT);
        ctx.drawTextWithShadow(mc.textRenderer, rest, x + 8 + mc.textRenderer.getWidth(name), y + 5, 0xFFFFFFFF);

        bx = x;
        by = y;
        bw = w;
        bh = h;
        hasBounds = true;
    }
}
