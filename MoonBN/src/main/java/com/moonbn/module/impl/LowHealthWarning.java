package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Красная пульсирующая рамка по краям экрана, когда здоровье ниже заданного. */
public class LowHealthWarning extends Feature {
    private final NumberSetting threshold = number("threshold", "Порог здоровья (сердечек)", 6, 1, 19, 1);
    private final NumberSetting strength = number("strength", "Сила эффекта (в процентах)", 60, 10, 100, 5);
    private final NumberSetting speed = number("speed", "Скорость пульсации", 1.0, 0.3, 3.0, 0.1);

    public LowHealthWarning() {
        super("lowhealth", "Low Health",
                "Когда здоровья остаётся меньше заданного, по краям экрана пульсирует красная рамка. Сила, порог и скорость настраиваются.",
                Category.VISUAL);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.player.isDead()) return;
        float hearts = (mc.player.getHealth() + mc.player.getAbsorptionAmount() * 0.0f) / 2.0f;
        if (hearts > threshold.get()) return;
        double need = Math.max(0.2, 1.0 - hearts / threshold.get());
        double pulse = 0.55 + 0.45 * Math.sin(System.currentTimeMillis() / 1000.0 * Math.PI * 2 * speed.get());
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        int layers = 10;
        for (int i = 0; i < layers; i++) {
            double fall = 1.0 - (double) i / layers;
            int a = (int) (255 * (strength.get() / 100.0) * need * pulse * fall * fall * 0.7);
            if (a <= 0) continue;
            int color = (Math.min(255, a) << 24) | 0xFF1020;
            int t = i * 4;
            ctx.fill(0, t, w, t + 4, color);
            ctx.fill(0, h - t - 4, w, h - t, color);
            ctx.fill(0, t + 4, 4 + t, h - t - 4, color);
            ctx.fill(w - t - 4, t + 4, w - t, h - t - 4, color);
        }
    }
}
