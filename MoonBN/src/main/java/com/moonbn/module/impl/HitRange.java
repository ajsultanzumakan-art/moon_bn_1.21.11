package com.moonbn.module.impl;

import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Расстояние до цели и до противника, которого вы ударили в последний раз. */
public class HitRange extends HudPanel {
    private static double lastHitDistance = -1;
    private static long lastHitAt;

    private final NumberSetting near = number("near", "Search Range (blocks)", 12, 4, 40, 1);
    private final BooleanSetting last = bool("last", "Show Last Hit Distance", true);
    private final NumberSetting good = number("good", "Green Up To (blocks)", 3.0, 1.5, 6.0, 0.1);

    public HitRange() {
        super("hitrange", "Hit Range",
                "Расстояние до вашей цели (кого бьёте, на кого смотрите или ближайшего игрока) и дистанция последнего удара. "
                        + "Зелёный цвет — цель в пределах заданной дальности.",
                6, 252);
    }

    public static void onHit(LivingEntity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        lastHitDistance = mc.player.distanceTo(target);
        lastHitAt = System.currentTimeMillis();
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        List<Line> out = new ArrayList<>();
        LivingEntity t = PvPTarget.get(mc, near.get());
        if (t != null) {
            double d = mc.player.distanceTo(t);
            int col = d <= good.get() ? 0xFF55FF77 : d <= good.get() + 1.5 ? 0xFFFFD84D : 0xFFFF5566;
            out.add(new Line(String.format(Locale.ROOT, "Range  %.2f", d), col));
        } else if (sample) {
            out.add(new Line("Range  2.84", 0xFF55FF77));
        }
        if (last.get() && lastHitDistance >= 0 && System.currentTimeMillis() - lastHitAt < 30000) {
            out.add(new Line(String.format(Locale.ROOT, "Last hit  %.2f", lastHitDistance), 0xFF9096A8));
        } else if (last.get() && sample) {
            out.add(new Line("Last hit  2.90", 0xFF9096A8));
        }
        return out;
    }
}
