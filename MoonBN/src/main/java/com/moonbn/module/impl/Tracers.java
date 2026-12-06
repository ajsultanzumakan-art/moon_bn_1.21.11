package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.gui.Draw;
import com.moonbn.gui.Projection;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Трассеры: линии от центра экрана к игрокам. */
public class Tracers extends Feature {
    private final NumberSetting range = number("range", "Дальность", 64, 8, 200, 4);

    public Tracers() {
        super("tracers", "Tracers",
                "Линии от низа прицела к игрокам. Друзья зелёные.",
                Category.VISUAL);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2 + 6;

        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == mc.player || other.isSpectator() || !other.isAlive()) continue;
            if (mc.player.distanceTo(other) > range.get() * FpsBoost.rangeScale()) continue;

            Vec3d body = com.moonbn.gui.WorldDraw.pos(other).add(0, other.getHeight() * 0.5, 0);
            int[] p = Projection.project(mc, body);
            if (p == null) continue;

            boolean friend = FriendManager.isFriend(other.getName().getString());
            Draw.line(ctx, cx, cy, p[0], p[1], friend ? 0xFF55FF77 : Draw.ACCENT);
        }
    }
}
