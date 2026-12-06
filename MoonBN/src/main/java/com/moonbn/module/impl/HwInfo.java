package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Информация: координаты, направление, измерение, скорость, FPS, пинг, время на сервере, здоровье и еда. */
public class HwInfo extends Feature {
    private static long sessionStart;

    private final BooleanSetting coords = bool("coords", "Координаты", true);
    private final BooleanSetting direction = bool("direction", "Направление взгляда", true);
    private final BooleanSetting dimension = bool("dimension", "Измерение", true);
    private final BooleanSetting speed = bool("speed", "Скорость передвижения", true);
    private final BooleanSetting fps = bool("fps", "FPS", true);
    private final BooleanSetting ping = bool("ping", "Пинг", true);
    private final BooleanSetting session = bool("session", "Время на сервере", true);
    private final BooleanSetting server = bool("server", "Название сервера", true);
    private final BooleanSetting bars = bool("bars", "Полоски здоровья и еды", true);
    private final NumberSetting offsetX = number("x", "Положение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Положение по вертикали", 30, 0, 600, 1);
    private final NumberSetting scale = number("scale", "Размер (в процентах)", 100, 50, 200, 10);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (в процентах)", 85, 10, 100, 5);

    private double lastX, lastZ;
    private boolean hasLast;
    private double bps;
    private int bx, by, bw, bh;
    private boolean hasBounds;

    public HwInfo() {
        super("hwinfo", "HW Info",
                "Панель с координатами, направлением, измерением, скоростью, FPS, пингом, временем на сервере "
                        + "и полосками здоровья и еды. Каждую строку можно выключить. Двигается мышкой во вкладке «Перемещение».",
                Category.HW);
    }

    /** Сбрасывает счётчик времени на сервере при входе в мир. */
    public static void resetSession() {
        sessionStart = System.currentTimeMillis();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null) return;
        if (sessionStart == 0) sessionStart = System.currentTimeMillis();
        if (hasLast) {
            double d = Math.hypot(player.getX() - lastX, player.getZ() - lastZ) * 20.0;
            bps += (d - bps) * 0.2;
        }
        lastX = player.getX();
        lastZ = player.getZ();
        hasLast = true;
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

    private static String dimensionName(MinecraftClient mc) {
        String id = mc.world.getRegistryKey().getValue().getPath();
        return switch (id) {
            case "overworld" -> "Обычный мир";
            case "the_nether" -> "Незер";
            case "the_end" -> "Энд";
            default -> id;
        };
    }

    private static String directionName(ClientPlayerEntity player) {
        String side = switch (player.getHorizontalFacing()) {
            case NORTH -> "север";
            case SOUTH -> "юг";
            case WEST -> "запад";
            case EAST -> "восток";
            default -> "";
        };
        return side + " " + Math.round(MathHelper.wrapDegrees(player.getYaw())) + "°";
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        List<String> lines = new ArrayList<>();
        if (coords.get()) {
            lines.add(String.format(Locale.ROOT, "XYZ: %d %d %d", (int) Math.floor(player.getX()),
                    (int) Math.floor(player.getY()), (int) Math.floor(player.getZ())));
        }
        if (direction.get()) lines.add("Взгляд: " + directionName(player));
        if (dimension.get()) lines.add("Мир: " + dimensionName(mc));
        if (speed.get()) lines.add(String.format(Locale.ROOT, "Скорость: %.1f бл/с", bps));
        if (fps.get()) lines.add("FPS: " + mc.getCurrentFps());
        if (ping.get() && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
            if (entry != null) lines.add("Пинг: " + entry.getLatency() + " мс");
        }
        if (server.get()) {
            var info = mc.getCurrentServerEntry();
            lines.add("Сервер: " + (info != null ? info.address : "одиночная игра"));
        }
        if (session.get()) lines.add("На сервере: " + Hw.clock((System.currentTimeMillis() - sessionStart) / 1000));

        if (lines.isEmpty() && !bars.get()) {
            if (!MenuScreen.isOpen()) return;
            lines.add("Все строки выключены");
        }

        TextRenderer tr = mc.textRenderer;
        int widest = tr.getWidth("Информация");
        for (String line : lines) widest = Math.max(widest, tr.getWidth(line));
        int w = Math.max(widest + 18, 110);
        int h = 22 + lines.size() * 12 + (bars.get() ? 22 : 0) + 4;
        float s = (float) (scale.get() / 100.0);
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Hw.begin(ctx, x, y, s);
        Draw.rounded(ctx, 0, 0, w, h, 6, Hw.background(opacity.getInt()));
        Draw.rounded(ctx, 0, 4, 2, h - 8, 1, Draw.ACCENT);
        ctx.drawTextWithShadow(tr, "HW Info", 8, 6, Draw.ACCENT_TEXT);
        ctx.fill(8, 17, w - 8, 18, 0xFF2A2140);
        int ry = 22;
        for (String line : lines) {
            ctx.drawTextWithShadow(tr, line, 8, ry, 0xFFE8E4F5);
            ry += 12;
        }
        if (bars.get()) {
            float hp = MathHelper.clamp(player.getHealth() / Math.max(1.0f, player.getMaxHealth()), 0.0f, 1.0f);
            float food = MathHelper.clamp(player.getHungerManager().getFoodLevel() / 20.0f, 0.0f, 1.0f);
            int barW = w - 16;
            Draw.rounded(ctx, 8, ry + 1, barW, 6, 3, 0xFF1A1426);
            if (hp > 0.01f) Draw.rounded(ctx, 8, ry + 1, Math.max(4, (int) (barW * hp)), 6, 3, 0xFFE0485A);
            Draw.rounded(ctx, 8, ry + 11, barW, 6, 3, 0xFF1A1426);
            if (food > 0.01f) Draw.rounded(ctx, 8, ry + 11, Math.max(4, (int) (barW * food)), 6, 3, 0xFFE0A24A);
        }
        Hw.end(ctx);

        bx = x;
        by = y;
        bw = Math.round(w * s);
        bh = Math.round(h * s);
        hasBounds = true;
    }
}
