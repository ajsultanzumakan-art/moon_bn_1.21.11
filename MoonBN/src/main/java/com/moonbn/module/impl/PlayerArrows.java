package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.gui.Draw;
import com.moonbn.gui.Projection;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Стрелки на игроков: вокруг прицела рисуются стрелки в сторону каждого игрока поблизости. */
public class PlayerArrows extends Feature {
    private final NumberSetting range = number("range", "Дальность (блоки)", 80, 8, 300, 4);
    private final NumberSetting radius = number("radius", "Расстояние от центра экрана", 60, 30, 200, 5);
    private final NumberSetting size = number("size", "Размер стрелки", 7, 4, 16, 1);
    private final NumberSetting maxCount = number("max", "Сколько стрелок показывать", 8, 1, 20, 1);
    private final BooleanSetting offscreenOnly = bool("offscreen", "Только для тех, кого не видно на экране", false);
    private final BooleanSetting friends = bool("friends", "Показывать друзей", true);
    private final BooleanSetting distance = bool("distance", "Подписывать расстояние", true);
    private final BooleanSetting names = bool("names", "Подписывать ники", false);

    public PlayerArrows() {
        super("arrows", "Player Arrows",
                "Вокруг прицела рисуются стрелки в сторону игроков, ближайшие первыми. Друзья зелёные. "
                        + "Можно показывать только тех, кого не видно на экране, и подписывать расстояние или ник.",
                Category.VISUAL);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity self = mc.player;
        if (self == null || mc.world == null) return;

        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        int cx = w / 2;
        int cy = h / 2;

        java.util.List<PlayerEntity> list = new java.util.ArrayList<>();
        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == self || other.isSpectator() || !other.isAlive()) continue;
            boolean friend = FriendManager.isFriend(other.getName().getString());
            if (friend && !friends.get()) continue;
            if (self.distanceTo(other) > range.get() * FpsBoost.rangeScale()) continue;
            list.add(other);
        }
        list.sort(java.util.Comparator.comparingDouble(self::distanceTo));

        int shown = 0;
        for (PlayerEntity other : list) {
            if (shown >= maxCount.getInt()) break;

            if (offscreenOnly.get()) {
                int[] p = Projection.project(mc, com.moonbn.gui.WorldDraw.pos(other).add(0, other.getHeight() * 0.5, 0));
                if (p != null && p[0] >= 0 && p[0] <= w && p[1] >= 0 && p[1] <= h) continue;
            }

            double dx = other.getX() - self.getX();
            double dz = other.getZ() - self.getZ();
            float toTarget = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            double rel = Math.toRadians(MathHelper.wrapDegrees(toTarget - mc.gameRenderer.getCamera().getYaw()));

            double sin = Math.sin(rel);
            double cos = Math.cos(rel);
            int tipX = (int) Math.round(cx + sin * radius.get());
            int tipY = (int) Math.round(cy - cos * radius.get());
            int s = size.getInt();
            int color = FriendManager.isFriend(other.getName().getString()) ? 0xFF55FF77 : Draw.ACCENT_TEXT;

            // две боковые линии от кончика назад, под углом 150 градусов к направлению
            for (int side = -1; side <= 1; side += 2) {
                double a = rel + Math.toRadians(150.0) * side;
                int bx = (int) Math.round(tipX + Math.sin(a) * s);
                int by = (int) Math.round(tipY - Math.cos(a) * s);
                Draw.line(ctx, tipX, tipY, bx, by, color);
                Draw.line(ctx, tipX + 1, tipY, bx + 1, by, color);
            }

            if (distance.get() || names.get()) {
                String label = (names.get() ? other.getName().getString() + " " : "")
                        + (distance.get() ? Math.round(self.distanceTo(other)) + " м" : "");
                int tx = (int) Math.round(cx + sin * (radius.get() - s - 8));
                int ty = (int) Math.round(cy - cos * (radius.get() - s - 8));
                ctx.drawCenteredTextWithShadow(mc.textRenderer, label.trim(), tx, ty - 4, color);
            }
            shown++;
        }
    }
}
