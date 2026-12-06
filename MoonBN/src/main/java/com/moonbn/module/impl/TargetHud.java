package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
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

/** Показывает скин, ник, ХП, броню и расстояние до противника, которого вы бьёте. Можно перетаскивать. */
public class TargetHud extends Feature {
    private static final EquipmentSlot[] GEAR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private static LivingEntity target;
    private static long lastHit;

    /** Для плавной анимации полоски здоровья и появления. */
    private static LivingEntity shownFor;
    private static float shownHealth;
    private static long appearedAt;

    private final NumberSetting duration = number("duration", "Время показа (сек)", 4, 1, 15, 1);
    private final NumberSetting offsetX = number("x", "Смещение по горизонтали", 0, -600, 600, 1);
    private final NumberSetting offsetY = number("y", "Смещение по вертикали", 45, -400, 400, 1);
    private final BooleanSetting showName = bool("name", "Показывать имя", true);
    private final BooleanSetting showBar = bool("bar", "Полоска здоровья", true);
    private final BooleanSetting showSkin = bool("skin", "Показывать скин игрока", true);
    private final BooleanSetting showArmor = bool("armor", "Показывать броню и предметы в руках", true);
    private final BooleanSetting showTotems = bool("totems", "Show Totem Pops", true);
    private final BooleanSetting showDistance = bool("distance", "Show Distance", true);
    private final BooleanSetting animate = bool("animate", "Анимация появления", true);
    private final NumberSetting style = number("style", "Стиль: 1 тёмный, 2 стекло, 3 компактный", 1, 1, 3, 1);
    private final NumberSetting barColor = number("barcolor", "Цвет полоски: 1 по здоровью, 2 акцент, 3 красный, 4 зелёный", 1, 1, 4, 1);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (в процентах)", 85, 10, 100, 5);
    private final NumberSetting scale = number("scale", "Размер (в процентах)", 100, 60, 200, 10);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public TargetHud() {
        super("targethud", "Target HUD",
                "Показывает скин, ник, ХП, броню и расстояние до противника, которого вы бьёте. Есть три стиля, "
                        + "анимация появления, цвет полоски, прозрачность и размер. Положение меняется во вкладке «Перемещение».",
                Category.VISUAL);
        setEnabledSilently(true);
    }

    public static void setTarget(LivingEntity entity) {
        target = entity;
        lastHit = System.currentTimeMillis();
    }

    /** Текущая цель, если её били не дольше seconds секунд назад. Нужна Таргет-ESP. */
    public static LivingEntity current(double seconds) {
        LivingEntity t = target;
        if (t == null || t.isRemoved() || !t.isAlive()) return null;
        return System.currentTimeMillis() - lastHit <= seconds * 1000.0 ? t : null;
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

    private int healthColor(float fraction) {
        return switch (barColor.getInt()) {
            case 2 -> Draw.ACCENT;
            case 3 -> 0xFFFF5566;
            case 4 -> 0xFF55FF77;
            default -> fraction > 0.5f ? 0xFF55FF77 : fraction > 0.25f ? 0xFFFFD84D : 0xFFFF5566;
        };
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        LivingEntity t = target;
        boolean valid = t != null && !t.isRemoved()
                && System.currentTimeMillis() - lastHit <= duration.get() * 1000.0;
        if (!valid) {
            // Пока открыто меню, показываем себя как образец, чтобы можно было двигать панель
            if (MenuScreen.isOpen()) t = mc.player; else return;
        }

        TextRenderer tr = mc.textRenderer;

        float hp = Math.max(0f, t.getHealth());
        float max = Math.max(1f, t.getMaxHealth());
        float absorption = t.getAbsorptionAmount();

        if (shownFor != t) {
            shownFor = t;
            shownHealth = hp;
            appearedAt = System.currentTimeMillis();
        }
        shownHealth += (hp - shownHealth) * 0.15f;
        float fraction = Math.max(0f, Math.min(1f, shownHealth / max));

        int st = style.getInt();
        boolean armorRow = showArmor.get() && st != 3;
        int w = st == 3 ? 130 : 160;
        int h = (st == 3 ? 38 : 44) + (armorRow ? 17 : 0);

        // анимация появления: плавное увеличение и подъём
        float appear = 1.0f;
        if (animate.get()) {
            float k = Math.min(1.0f, (System.currentTimeMillis() - appearedAt) / 260.0f);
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
        int bg = (st == 2 ? Math.min(alpha, 130) : alpha) << 24 | (st == 2 ? 0x1A1030 : 0x0B0714);
        if (st == 2) Draw.rounded(ctx, -1, -1, w + 2, h + 2, 7, 0x60000000 | (Draw.ACCENT & 0xFFFFFF));
        Draw.rounded(ctx, 0, 0, w, h, 6, bg);
        if (st != 2) Draw.rounded(ctx, 0, 4, 2, h - 8, 1, Draw.ACCENT);

        // скин или первая буква имени
        String name = t.getName().getString();
        int face = st == 3 ? 24 : 28;
        if (showSkin.get() && t instanceof AbstractClientPlayerEntity p) {
            PlayerSkinDrawer.draw(ctx, p.getSkin(), 6, 8, face);
        } else {
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
            Draw.rounded(ctx, 6, 8, face, face, 6, Draw.ACCENT);
            ctx.drawTextWithShadow(tr, initial, 6 + (face - tr.getWidth(initial)) / 2, 8 + face / 2 - 4, 0xFFFFFFFF);
        }

        int tx = 6 + face + 6;
        String hpNumber = String.format(Locale.ROOT, "%.1f", hp);
        ctx.drawTextWithShadow(tr, hpNumber, w - 6 - tr.getWidth(hpNumber), 7, 0xFFFFFFFF);
        if (showName.get()) {
            ctx.drawTextWithShadow(tr, tr.trimToWidth(name, w - tx - 40), tx, 7, 0xFFFFFFFF);
        }

        if (showBar.get()) {
            int barW = w - tx - 8;
            Draw.rounded(ctx, tx, 21, barW, 6, 3, 0xFF0E0E16);
            int filled = (int) (barW * fraction);
            if (filled > 0) Draw.rounded(ctx, tx, 21, filled, 6, 3, healthColor(fraction));
        }

        String info = showDistance.get() ? String.format(Locale.ROOT, "%.1f м", mc.player.distanceTo(t)) : "";
        if (absorption > 0f) info += String.format(Locale.ROOT, "   +%.1f", absorption);
        int pops = showTotems.get() && t instanceof AbstractClientPlayerEntity ? TotemCounter.pops(name) : 0;
        if (pops > 0) info += "   T " + pops;
        ctx.drawTextWithShadow(tr, info, tx, 32, pops > 0 ? 0xFFFFD84D : 0xFF9096A8);

        // броня и предметы в руках (уменьшенные значки)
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
}
