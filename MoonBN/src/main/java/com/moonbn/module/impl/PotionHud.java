package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Панель активных эффектов: название, уровень и оставшееся время. Можно перетаскивать. */
public class PotionHud extends Feature {
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private final NumberSetting offsetX = number("x", "Смещение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Смещение по вертикали", 40, 0, 600, 1);
    private final BooleanSetting showTime = bool("time", "Показывать время", true);
    private final BooleanSetting showLevel = bool("level", "Показывать уровень", true);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public PotionHud() {
        super("potionhud", "Active Potions",
                "Панель эффектов с уровнем и оставшимся временем. Положение меняется во вкладке «Перемещение».",
                Category.COMBAT_HUD);
        setEnabledSilently(true);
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

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;

        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) return;

        // Ночное зрение от Фуллбрайта не показываем, это не настоящее зелье
        Feature fullbright = FeatureManager.get("fullbright");
        boolean hideNightVision = fullbright != null && fullbright.isEnabled();

        List<StatusEffectInstance> effects = new ArrayList<>();
        for (StatusEffectInstance effect : player.getStatusEffects()) {
            if (hideNightVision && effect.getEffectType().equals(StatusEffects.NIGHT_VISION)) continue;
            effects.add(effect);
        }

        // Пока открыто меню и эффектов нет, показываем образец, чтобы панель можно было двигать
        if (effects.isEmpty() && MenuScreen.isOpen()) {
            effects.add(new StatusEffectInstance(StatusEffects.SPEED, 9000, 1));
            effects.add(new StatusEffectInstance(StatusEffects.STRENGTH, 2400, 1));
            effects.add(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 0));
        }
        if (effects.isEmpty()) return;

        effects.sort(Comparator.comparingInt(
                (StatusEffectInstance e) -> e.isInfinite() ? Integer.MAX_VALUE : e.getDuration()).reversed());

        TextRenderer tr = mc.textRenderer;
        int count = effects.size();
        String[] names = new String[count];
        String[] times = new String[count];
        int widest = 0;

        for (int i = 0; i < count; i++) {
            StatusEffectInstance effect = effects.get(i);
            String text = effect.getEffectType().value().getName().getString();
            if (showLevel.get() && effect.getAmplifier() > 0) {
                text += " " + roman(effect.getAmplifier() + 1);
            }
            names[i] = text;
            times[i] = showTime.get() ? formatTime(effect) : "";

            int rowWidth = 18 + tr.getWidth(text) + (times[i].isEmpty() ? 0 : 12 + tr.getWidth(times[i])) + 8;
            widest = Math.max(widest, rowWidth);
        }

        int w = Math.max(110, widest);
        int h = 23 + count * 13 + 3;
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Draw.rounded(ctx, x, y, w, h, 6, 0xD0121218);
        ctx.drawTextWithShadow(tr, "Active Potions", x + 8, y + 7, 0xFFFFFFFF);
        ctx.fill(x + 8, y + 18, x + w - 8, y + 19, 0xFF2A2A38);

        int ry = y + 23;
        for (int i = 0; i < count; i++) {
            StatusEffectInstance effect = effects.get(i);
            int rgb = 0xFF000000 | effect.getEffectType().value().getColor();

            Draw.rounded(ctx, x + 8, ry + 2, 5, 5, 2, rgb);
            ctx.drawTextWithShadow(tr, names[i], x + 18, ry, 0xFFFFFFFF);
            if (!times[i].isEmpty()) {
                boolean ending = !effect.isInfinite() && effect.getDuration() <= 200;
                ctx.drawTextWithShadow(tr, times[i], x + w - 8 - tr.getWidth(times[i]), ry,
                        ending ? 0xFFFF5566 : 0xFF9096A8);
            }
            ry += 13;
        }

        bx = x;
        by = y;
        bw = w;
        bh = h;
        hasBounds = true;
    }

    private static String roman(int level) {
        return level >= 1 && level <= ROMAN.length ? ROMAN[level - 1] : String.valueOf(level);
    }

    private static String formatTime(StatusEffectInstance effect) {
        if (effect.isInfinite()) return "--:--";
        int seconds = effect.getDuration() / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
