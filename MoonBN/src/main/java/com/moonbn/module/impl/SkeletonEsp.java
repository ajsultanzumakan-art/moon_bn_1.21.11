package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Скелет-ESP: кости игроков в 3D. Руки и ноги качаются вместе с шагом игрока, голова повёрнута как у него. */
public class SkeletonEsp extends Feature {
    private final NumberSetting range = number("range", "Дальность (блоки)", 40, 8, 120, 4);
    private final NumberSetting colorMode = number("color", "Цвет: 1 по здоровью, 2 акцентный, 3 белый, 4 красный", 1, 1, 4, 1);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (в процентах)", 90, 10, 100, 5);
    private final NumberSetting thickness = number("thickness", "Толщина линий", 1.5, 0.5, 4, 0.5);
    private final BooleanSetting walls = bool("walls", "Видно сквозь стены", true);
    private final BooleanSetting head = bool("head", "Рисовать голову", true);
    private final BooleanSetting joints = bool("joints", "Точки на суставах", true);
    private final BooleanSetting friends = bool("friends", "Друзей показывать зелёным", true);
    private final NumberSetting maxCount = number("max", "Не больше игроков за кадр", 10, 1, 30, 1);

    public SkeletonEsp() {
        super("skeletonesp", "Skeleton ESP",
                "Скелет игроков в 3D: голова, позвоночник, плечи, руки, таз и ноги. Руки и ноги качаются по шагу игрока, "
                        + "голова смотрит туда же, куда он. Цвет, прозрачность, толщина и видимость сквозь стены настраиваются.",
                Category.VISUAL);
    }

    private int color(PlayerEntity p) {
        int a = (int) (alpha.get() * 255 / 100);
        if (friends.get() && FriendManager.isFriend(p.getName().getString())) return Lines.withAlpha(0xFF55FF77, a);
        int base = switch (colorMode.getInt()) {
            case 2 -> Draw.ACCENT_TEXT;
            case 3 -> 0xFFFFFFFF;
            case 4 -> 0xFFFF5566;
            default -> {
                float f = Math.max(0f, Math.min(1f, p.getHealth() / Math.max(1f, p.getMaxHealth())));
                yield f > 0.5f ? 0xFF55FF77 : f > 0.25f ? 0xFFFFD84D : 0xFFFF5566;
            }
        };
        return Lines.withAlpha(base, a);
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        WorldDraw.walls(walls.get());

        List<PlayerEntity> list = new ArrayList<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || p.isSpectator() || !p.isAlive()) continue;
            if (mc.player.distanceTo(p) > range.get() * FpsBoost.rangeScale()) continue;
            list.add(p);
        }
        list.sort(java.util.Comparator.comparingDouble(mc.player::distanceTo));
        int drawn = 0;
        for (PlayerEntity p : list) {
            if (drawn++ >= maxCount.getInt()) break;
            draw(p);
        }
    }

    private void draw(PlayerEntity p) {
        float delta = WorldDraw.delta();
        double body = Math.toRadians(MathHelper.lerpAngleDegrees(delta, p.lastBodyYaw, p.getBodyYaw()));
        double headYaw = Math.toRadians(MathHelper.lerpAngleDegrees(delta, p.lastHeadYaw, p.getHeadYaw()));
        // вперёд и вправо относительно корпуса (в майнкрафте yaw 0 смотрит на +Z)
        double fx = -Math.sin(body), fz = Math.cos(body);
        double rx = -Math.cos(body), rz = -Math.sin(body);

        double swing = p.limbAnimator.getAnimationProgress(delta) * 0.6662;
        double amp = Math.min(1.0, p.limbAnimator.getAmplitude(delta) * 1.5) * 0.9;
        double legA = Math.cos(swing) * amp;
        double armA = Math.cos(swing + Math.PI) * amp;

        double k = p.getHeight() / 1.8;
        Vec3d o = WorldDraw.pos(p);
        int col = color(p);
        double th = thickness.get();

        Vec3d neck = o.add(0, 1.42 * k, 0);
        Vec3d hip = o.add(0, 0.72 * k, 0);
        Vec3d shL = neck.add(-rx * 0.3, -0.02, -rz * 0.3);
        Vec3d shR = neck.add(rx * 0.3, -0.02, rz * 0.3);
        Vec3d hipL = hip.add(-rx * 0.12, 0, -rz * 0.12);
        Vec3d hipR = hip.add(rx * 0.12, 0, rz * 0.12);

        double arm = 0.65 * k;
        double leg = 0.72 * k;
        Vec3d handL = shL.add(fx * Math.sin(armA) * arm, -Math.cos(armA) * arm, fz * Math.sin(armA) * arm);
        Vec3d handR = shR.add(-fx * Math.sin(armA) * arm, -Math.cos(armA) * arm, -fz * Math.sin(armA) * arm);
        Vec3d footL = hipL.add(fx * Math.sin(legA) * leg, -Math.cos(legA) * leg, fz * Math.sin(legA) * leg);
        Vec3d footR = hipR.add(-fx * Math.sin(legA) * leg, -Math.cos(legA) * leg, -fz * Math.sin(legA) * leg);

        WorldDraw.line(neck, hip, col, th);
        WorldDraw.line(shL, shR, col, th);
        WorldDraw.line(shL, handL, col, th);
        WorldDraw.line(shR, handR, col, th);
        WorldDraw.line(hipL, hipR, col, th);
        WorldDraw.line(hipL, footL, col, th);
        WorldDraw.line(hipR, footR, col, th);

        if (head.get()) {
            Vec3d center = o.add(0, 1.42 * k + 0.28 * k, 0);
            WorldDraw.line(neck, center.add(0, -0.25 * k, 0), col, th);
            double hx = -Math.sin(headYaw), hz = Math.cos(headYaw);
            double sx = -Math.cos(headYaw), sz = -Math.sin(headYaw);
            double s = 0.25 * k;
            Vec3d[] c = new Vec3d[4];
            for (int i = 0; i < 4; i++) {
                double u = (i == 0 || i == 3) ? -1 : 1;
                double v = (i < 2) ? -1 : 1;
                c[i] = center.add(sx * s * u + hx * s * v, 0, sz * s * u + hz * s * v);
            }
            for (int i = 0; i < 4; i++) {
                Vec3d a = c[i], b = c[(i + 1) % 4];
                WorldDraw.line(a.add(0, s, 0), b.add(0, s, 0), col, th);
                WorldDraw.line(a.add(0, -s, 0), b.add(0, -s, 0), col, th);
                WorldDraw.line(a.add(0, -s, 0), a.add(0, s, 0), col, th);
            }
        }
        if (joints.get()) {
            for (Vec3d j : new Vec3d[]{neck, hip, handL, handR, footL, footR}) {
                double d = 0.04 * k;
                WorldDraw.quad(j.add(-d, -d, 0), j.add(d, -d, 0), j.add(d, d, 0), j.add(-d, d, 0), col);
                WorldDraw.quad(j.add(0, -d, -d), j.add(0, -d, d), j.add(0, d, d), j.add(0, d, -d), col);
            }
        }
    }
}
