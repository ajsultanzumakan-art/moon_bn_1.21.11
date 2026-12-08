package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.ColorSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import java.util.Locale;

/** Индикатор выбранной цели: имя, здоровье, дистанция, броня, предметы в руках. */
public class TargetHud extends Feature {
    public static LivingEntity target;
    public static int targetTime;

    public static void setTarget(LivingEntity t) {
        target = t;
        targetTime = (int) System.currentTimeMillis();
    }

    public static void clear() {
        target = null;
    }

    public static LivingEntity current(int seconds) {
        if (target == null) return null;
        long now = System.currentTimeMillis();
        if (now - targetTime > seconds * 1000L) { clear(); return null; }
        return target;
    }

    public static LivingEntity current(double seconds) {
        return current((int) seconds);
    }

    private final BooleanSetting enabled = bool("enabled", "Включить TargetHUD", true);
    private final NumberSetting style = number("style", "Стиль: 1 Modern, 2 Minimal, 3 Compact, 4 Purple, 5 Dark, 6 RGB", 1, 1, 6, 1);
    private final BooleanSetting showName = bool("name", "Имя", true);
    private final BooleanSetting showBar = bool("bar", "Полоса здоровья", true);
    private final BooleanSetting showDistance = bool("distance", "Дистанция", true);
    private final BooleanSetting showArmor = bool("armor", "Броня", true);
    private final BooleanSetting showSkin = bool("skin", "Скин/буква", true);
    private final BooleanSetting showTotems = bool("totems", "Попы тотема", true);
    private final BooleanSetting animate = bool("animate", "Плавное появление", true);
    private final NumberSetting scale = number("scale", "Размер (%)", 100, 50, 200, 5);
    private final NumberSetting offsetX = number("offsetx", "Смещение X", 0, -1000, 1000, 10);
    private final NumberSetting offsetY = number("offsety", "Смещение Y", 0, -1000, 1000, 10);
    private final NumberSetting opacity = number("opacity", "Прозрачность (%)", 90, 0, 100, 5);
    private final ColorSetting barColor = new ColorSetting("barcolor", "Цвет полосы здоровья", 0xFF00FF96);

    private long appearedAt;
    private float shownHealth = 20f;
    private float max = 20f;

    private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public TargetHud() {
        super("targethud", "Target HUD",
                "Красивый индикатор выбранной цели: имя, здоровье, дистанция, броня, предметы в руках.",
                Category.VISUAL);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        appearedAt = System.currentTimeMillis();
    }

    public void onRender(MinecraftClient mc, DrawContext ctx, float tickDelta) {
        if (!enabled.get() || target == null || mc.player == null) return;
        long now = System.currentTimeMillis();
        if (now - targetTime > 4000) { target = null; return; }

        LivingEntity t = target;
        float hp = t.getHealth();
        max = t.getMaxHealth();
        shownHealth += (hp - shownHealth) * 0.15f;
        float fraction = Math.max(0f, Math.min(1f, shownHealth / max));
        float absorption = t.getAbsorptionAmount();

        int st = style.getInt();
        boolean armorRow = showArmor.get() && st != 3;
        int w = st == 3 ? 130 : 160;
        int h = (st == 3 ? 38 : 44) + (armorRow ? 17 : 0);

        float appear = 1.0f;
        if (animate.get()) {
            float k = Math.min(1.0f, (now - appearedAt) / 260.0f);
            appear = 1.0f - (1.0f - k) * (1.0f - k);
        }
        float s = (float) (scale.get() / 100.0) * (0.85f + 0.15f * appear);
        int x = ctx.getScaledWindowWidth() / 2 + offsetX.getInt() - Math.round(w * (float) (scale.get() / 100.0) / 2);
        int y = ctx.getScaledWindowHeight() / 2 + offsetY.getInt();
        float slide = (1.0f - appear) * 8.0f;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x + w * (float) (scale.get() / 100.0) / 2.0f, y + h * (float) (scale.get() / 100.0) / 2.0f + slide);
        ctx.getMatrices().scale(s, s);
        ctx.getMatrices().translate(-w / 2.0f, -h / 2.0f);

        int alpha = Math.max(0, Math.min(255, opacity.getInt() * 255 / 100));
        int bg;
        int accent;
        if (st == 4) {
            accent = 0xFFB066FF;
            bg = alpha << 24 | 0x0B0714;
        } else if (st == 5) {
            accent = 0xFF4A4A4A;
            bg = alpha << 24 | 0x0A0A0A;
        } else if (st == 6) {
            int hue = (int) ((now / 20L) % 360);
            accent = hsv(hue, 1.0f, 1.0f) | 0xFF000000;
            bg = alpha << 24 | 0x0B0714;
        } else {
            accent = Draw.ACCENT;
            bg = (st == 2 ? Math.min(alpha, 130) : alpha) << 24 | (st == 2 ? 0x1A1030 : 0x0B0714);
        }

        if (st == 2) Draw.rounded(ctx, -1, -1, w + 2, h + 2, 7, 0x60000000 | (accent & 0xFFFFFF));
        Draw.rounded(ctx, 0, 0, w, h, 6, bg);
        if (st != 2) Draw.rounded(ctx, 0, 4, 2, h - 8, 1, accent);

        TextRenderer tr = mc.textRenderer;
        String name = t.getName().getString();
        int face = st == 3 ? 24 : 28;
        if (showSkin.get() && t instanceof AbstractClientPlayerEntity p) {
            PlayerSkinDrawer.draw(ctx, p.getSkin(), 6, 8, face);
        } else {
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
            Draw.rounded(ctx, 6, 8, face, face, 6, accent);
            ctx.drawTextWithShadow(tr, initial, 6 + (face - tr.getWidth(initial)) / 2, 8 + face / 2 - 4, 0xFFFFFFFF);
        }

        int tx = 6 + face + 6;
        String hpNumber = String.format(Locale.ROOT, "%.1f", shownHealth);
        ctx.drawTextWithShadow(tr, hpNumber, w - 6 - tr.getWidth(hpNumber), 7, 0xFFFFFFFF);
        if (showName.get()) {
            ctx.drawTextWithShadow(tr, tr.trimToWidth(name, w - tx - 40), tx, 7, 0xFFFFFFFF);
        }

        if (showBar.get()) {
            int barW = w - tx - 8;
            Draw.rounded(ctx, tx, 21, barW, 6, 3, 0xFF0E0E16);
            int filled = (int) (barW * fraction);
            if (filled > 0) Draw.rounded(ctx, tx, 21, filled, 6, 3, barColor.get());
        }

        String info = showDistance.get() ? String.format(Locale.ROOT, "%.1f м", mc.player.distanceTo(t)) : "";
        if (absorption > 0f) info += String.format(Locale.ROOT, "   +%.1f", absorption);
        int pops = showTotems.get() && t instanceof AbstractClientPlayerEntity ? TotemCounter.pops(name) : 0;
        if (pops > 0) info += "   T " + pops;
        ctx.drawTextWithShadow(tr, info, tx, 32, pops > 0 ? 0xFFFFD84D : 0xFF9096A8);

        if (armorRow) {
            int ax = 6;
            for (EquipmentSlot slot : GEAR) {
                ItemStack stack = t.getEquippedStack(slot);
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate((float) ax, 43.0f);
                ctx.getMatrices().scale(0.75f, 0.75f);
                if (!stack.isEmpty()) ctx.drawItem(stack, 0, 0);
                ctx.getMatrices().popMatrix();
                ax += 14;
            }
        }
        ctx.getMatrices().popMatrix();

        bx = x;
        by = y;
        bw = Math.round(w * (float) (scale.get() / 100.0));
        bh = Math.round(h * (float) (scale.get() / 100.0));
        hasBounds = true;
    }

    // --- цвета ---
    private int healthColor(float fraction) {
        if (fraction > 0.6f) return 0xFF00FF00;
        if (fraction > 0.3f) return 0xFFFFFF00;
        return 0xFFFF0000;
    }

    private int hsv(int h, float s, float v) {
        int i = h / 60 % 6;
        float f = h / 60.0f - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static boolean active() {
        TargetHud self = Combat.feature("targethud", TargetHud.class);
        return self != null && self.isEnabled() && self.enabled.get();
    }

    public int bx, by, bw, bh;
    public boolean hasBounds;
}
