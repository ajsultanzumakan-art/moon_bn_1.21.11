package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

/** Хитмаркер: крестик у прицела и звук при ударе. */
public class Hitmarker extends Feature {
    private final BooleanSetting sound = bool("sound", "Звук при ударе", true);
    private final NumberSetting size = number("size", "Размер", 5, 2, 14, 1);
    private final NumberSetting duration = number("duration", "Длительность (мс)", 300, 100, 1000, 50);

    private long lastHit;

    public Hitmarker() {
        super("hitmarker", "Hitmarker",
                "Крестик вокруг прицела и звук при каждом ударе (руками, КиллАурой или ТриггерБотом).",
                Category.VISUAL);
    }

    public static void onAttack() {
        Feature feature = FeatureManager.get("hitmarker");
        if (feature instanceof Hitmarker self && self.isEnabled()) self.hit();
    }

    private void hit() {
        lastHit = System.currentTimeMillis();
        if (sound.get()) {
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.4f));
        }
    }

    @Override
    public void onHud(DrawContext ctx) {
        long age = System.currentTimeMillis() - lastHit;
        if (lastHit == 0 || age > duration.getInt()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int alpha = (int) (255 * (1.0 - (double) age / duration.getInt()));
        int color = (alpha << 24) | 0xFFFFFF;

        int s = size.getInt();
        int gap = 3;
        for (int i = gap; i < gap + s; i++) {
            ctx.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
            ctx.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
            ctx.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
            ctx.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
        }
    }
}
