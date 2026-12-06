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
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Панель брони: четыре предмета с прочностью в процентах. */
public class ArmorHud extends Feature {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final BooleanSetting percent = bool("percent", "Показывать прочность в процентах", true);
    private final NumberSetting offsetX = number("x", "Смещение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Смещение по вертикали", 200, 0, 600, 1);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public ArmorHud() {
        super("armorhud", "Armor HUD",
                "Панель с надетой бронёй и её прочностью. Двигается во вкладке «Перемещение».",
                Category.VISUAL);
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

        boolean any = false;
        for (EquipmentSlot slot : SLOTS) {
            if (!player.getEquippedStack(slot).isEmpty()) any = true;
        }
        if (!any && !MenuScreen.isOpen()) return;

        TextRenderer tr = mc.textRenderer;
        int x = offsetX.getInt();
        int y = offsetY.getInt();
        int rowH = 20;
        int w = percent.get() ? 58 : 28;
        int h = 8 + SLOTS.length * rowH;

        Draw.rounded(ctx, x, y, w, h, 6, 0xD0121218);

        int ry = y + 4;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty()) {
                ctx.drawItem(stack, x + 6, ry + 1);
                if (percent.get() && stack.getMaxDamage() > 0) {
                    int left = Math.round((stack.getMaxDamage() - stack.getDamage()) * 100.0f / stack.getMaxDamage());
                    int color = left > 50 ? 0xFF55FF77 : left > 20 ? 0xFFFFD155 : 0xFFFF5555;
                    ctx.drawTextWithShadow(tr, left + "%", x + 26, ry + 5, color);
                }
            }
            ry += rowH;
        }

        bx = x;
        by = y;
        bw = w;
        bh = h;
        hasBounds = true;
    }
}
