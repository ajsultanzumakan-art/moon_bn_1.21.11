package com.moonbn.module.impl;

import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Счётчик ударов подряд: сбрасывается, если вы долго не бьёте или сами получили урон. */
public class ComboCounter extends HudPanel {
    private static int combo;
    private static int best;
    private static long lastHit;

    private final NumberSetting timeout = number("timeout", "Reset After No Hit (seconds)", 3, 1, 10, 1);
    private final BooleanSetting resetOnHurt = bool("hurt", "Reset When I Take Damage", true);
    private final BooleanSetting showBest = bool("best", "Show Best Combo", true);

    private int lastHurtTime;

    public ComboCounter() {
        super("combocounter", "Combo Counter",
                "Сколько ударов вы нанесли подряд. Сбрасывается через несколько секунд без ударов или когда вам нанесли урон.",
                6, 216);
    }

    public static void onHit() {
        combo++;
        best = Math.max(best, combo);
        lastHit = System.currentTimeMillis();
    }

    public static void reset() {
        combo = 0;
        best = 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        if (combo > 0 && System.currentTimeMillis() - lastHit > timeout.get() * 1000.0) combo = 0;
        if (resetOnHurt.get() && p.hurtTime > lastHurtTime && lastHurtTime == 0) combo = 0;
        lastHurtTime = p.hurtTime;
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        List<Line> out = new ArrayList<>();
        if (combo <= 0 && !sample) return out;
        int c = combo > 0 ? combo : 3;
        out.add(new Line(String.format(Locale.ROOT, "Combo  x%d", c), c >= 5 ? 0xFFFFD84D : 0xFFFFFFFF));
        if (showBest.get()) out.add(new Line("Best  x" + Math.max(best, c), 0xFF9096A8));
        return out;
    }
}
