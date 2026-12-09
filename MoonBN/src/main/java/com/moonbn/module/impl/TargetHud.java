package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

/**
 * Target HUD — показывает имя выбранной цели, её HP и полоску здоровья.
 * <p>
 * Работает независимо от Target ESP. Перетаскивается во вкладке «Перемещение».
 */
public class TargetHud extends Feature {
    private final NumberSetting x = number("x", "Положение по горизонтали", 6, 0, 2000, 1);
    private final NumberSetting y = number("y", "Положение по вертикали", 80, 0, 1200, 1);
    private final NumberSetting scale = number("scale", "Размер", 1.0, 0.6, 2.5, 0.1);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (процентов)", 70, 0, 100, 5);

    private static LivingEntity currentTarget;
    private float shownHp = -1f; // плавное значение HP для анимации полоски

    private int bx, by, bw, bh;
    private boolean has;

    public TargetHud() {
        super("targethud", "Target HUD",
                "Показывает имя цели, HP и полоску здоровья. Перетаскивается во вкладке «Перемещение».",
                Category.COMBAT_HUD);
    }

    /** Устанавливает цель (вызывается при ударе по сущности). */
    public static void setTarget(LivingEntity entity) {
        currentTarget = entity;
    }

    public static LivingEntity getTarget() {
        return currentTarget;
    }

    @Override public boolean isMovable() { return true; }
    @Override public int[] getHudBounds() { return has ? new int[]{bx, by, bw, bh} : null; }
    @Override public void moveBy(int dx, int dy) { x.set(x.get() + dx); y.set(y.get() + dy); }

    @Override
    public void onTick(MinecraftClient client) {
        if (currentTarget == null) return;
        if (!currentTarget.isAlive() || currentTarget.getHealth() <= 0) {
            currentTarget = null;
            shownHp = -1f;
        }
    }

    @Override
    public void onHud(DrawContext ctx) {
        has = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || currentTarget == null) return;

        float hp = currentTarget.getHealth();
        float maxHp = currentTarget.getMaxHealth();
        if (shownHp < 0) shownHp = hp;
        // Плавное изменение полоски
        shownHp += (hp - shownHp) * 0.15f;

        String name = currentTarget.getName().getString();
        String hpText = String.format("%.1f / %.1f", hp, maxHp);

        float s = (float) scale.get();
        int w = Math.max(mc.textRenderer.getWidth(name), mc.textRenderer.getWidth(hpText)) + 16;
        int h = 34;

        Hw.begin(ctx, x.getInt(), y.getInt(), s);
        Draw.rounded(ctx, 0, 0, w, h, 5, Hw.background(opacity.getInt()));

        // Имя
        ctx.drawTextWithShadow(mc.textRenderer, name, 8, 5, 0xFFFFFFFF);

        // Полоска здоровья
        float ratio = Math.max(0f, Math.min(1f, shownHp / maxHp));
        int barW = w - 16;
        int barY = 20;
        Draw.rounded(ctx, 8, barY, barW, 5, 2, 0xFF000000);
        int hpColor = ratio > 0.5f ? 0xFF55FF55 : (ratio > 0.25f ? 0xFFFFAA00 : 0xFFFF5555);
        Draw.rounded(ctx, 8, barY, (int) (barW * ratio), 5, 2, hpColor);

        // HP текст
        ctx.drawTextWithShadow(mc.textRenderer, hpText, 8, barY + 8, 0xFFAAAAAA);

        Hw.end(ctx);

        bx = x.getInt(); by = y.getInt(); bw = (int) (w * s); bh = (int) (h * s);
        has = true;
    }

    @Override
    public void onDisable() {
        currentTarget = null;
        shownHp = -1f;
    }
}
