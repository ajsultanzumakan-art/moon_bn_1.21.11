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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/** Метки над игроками: ник, ХП и расстояние. Друзья подсвечены зелёным. Видны через стены. */
public class Nametags extends Feature {
    private final NumberSetting range = number("range", "Дальность показа", 48, 8, 128, 4);
    private final BooleanSetting hp = bool("hp", "Показывать ХП", true);
    private final BooleanSetting distance = bool("distance", "Показывать расстояние", true);

    public Nametags() {
        super("nametags", "Nametags",
                "Над игроками на экране: ник, ХП и расстояние. Друзья отмечены зелёным.",
                Category.VISUAL);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == mc.player || other.isSpectator() || !other.isAlive()) continue;
            double dist = mc.player.distanceTo(other);
            if (dist > range.get()) continue;

            Vec3d head = com.moonbn.gui.WorldDraw.pos(other).add(0, other.getHeight() + 0.35, 0);
            int[] p = Projection.project(mc, head);
            if (p == null) continue;

            String name = other.getName().getString();
            boolean friend = FriendManager.isFriend(name);
            StringBuilder text = new StringBuilder(name);
            if (hp.get()) {
                text.append("  ").append(String.format(Locale.ROOT, "%.1f", other.getHealth() + other.getAbsorptionAmount())).append(" ХП");
            }
            if (distance.get()) text.append("  ").append((int) dist).append(" м");

            String s = text.toString();
            int w = mc.textRenderer.getWidth(s) + 10;
            int x = p[0] - w / 2;
            int y = p[1] - 12;

            Draw.rounded(ctx, x, y, w, 12, 4, 0xB0101018);
            if (friend) Draw.rounded(ctx, x, y + 11, w, 1, 0, 0xFF55FF77);
            else Draw.rounded(ctx, x, y + 11, w, 1, 0, Draw.ACCENT);
            ctx.drawTextWithShadow(mc.textRenderer, s, x + 5, y + 2, friend ? 0xFF55FF77 : 0xFFFFFFFF);
        }
    }
}
