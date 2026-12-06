package com.moonbn.hw;

import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Общие мелочи ХВ Хелпера: уведомления, оформление HUD, сброс настроек. */
public final class Hw {
    /** Тёмно-фиолетовая подложка HUD, прозрачность в процентах. */
    public static int background(int opacityPercent) {
        int alpha = Math.max(0, Math.min(255, opacityPercent * 255 / 100));
        return (alpha << 24) | 0x0B0714;
    }

    public static void begin(DrawContext ctx, int x, int y, float scale) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate((float) x, (float) y);
        ctx.getMatrices().scale(scale, scale);
    }

    public static void end(DrawContext ctx) {
        ctx.getMatrices().popMatrix();
    }

    private Hw() {}

    /** Сообщение в чат (видно только тебе), по желанию со звуком. */
    public static void alert(String text, Formatting color, boolean sound) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        mc.player.sendMessage(Text.literal("ХВ Хелпер > " + text).formatted(color), false);
        if (sound) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f));
        }
    }

    /** Возвращает настройки всех функций ХВ Хелпера к значениям по умолчанию. */
    public static void resetSettings() {
        for (Feature f : FeatureManager.byCategory(Category.HW)) f.resetSettings();
    }

    /** Время в виде м:сс или ч:мм:сс. */
    public static String clock(long totalSeconds) {
        long s = Math.max(0, totalSeconds);
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, sec) : String.format("%d:%02d", m, sec);
    }
}
