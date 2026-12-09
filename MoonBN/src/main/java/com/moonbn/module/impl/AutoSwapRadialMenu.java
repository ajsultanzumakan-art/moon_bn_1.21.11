package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.StringSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/** Круговое меню быстрого переключения предметов (радиальное). */
public class AutoSwapRadialMenu extends Feature {
    private final StringSetting key = new StringSetting("key", "Клавиша (GLFW)", "R");
    private final NumberSetting radius = number("radius", "Радиус меню (px)", 80, 40, 160, 5);
    private final NumberSetting sectors = number("sectors", "Количество секторов", 8, 4, 12, 1);
    private final BooleanSetting showLabels = bool("labels", "Показывать названия", true);
    private final BooleanSetting closeOnSelect = bool("closeonselect", "Закрывать после выбора", true);

    private static final String[] DEFAULT_ITEMS = {
            "sword", "bow", "shield", "totem", "gapple", "pearl", "water", "pickaxe"
    };

    private boolean open = false;
    private int selected = -1;

    public AutoSwapRadialMenu() {
        super("autoswapradialmenu", "AutoSwap Radial Menu",
                "Круговое меню по центру экрана для быстрого переключения предметов. "
                        + "Наведи мышью на сектор и отпусти клавишу для выбора.",
                Category.COMBAT);
    }

    public void toggle() { open = !open; }

    public boolean isOpen() { return open; }

    @Override
    public void onHud(DrawContext ctx) {
        if (!open) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int r = (int) radius.get();
        int n = (int) sectors.get();
        if (n < 3) n = 3;

        // подсветка выбранного сектора по позиции мыши
        double mx = mc.mouse.getX() / mc.getWindow().getScaleFactor();
        double my = mc.mouse.getY() / mc.getWindow().getScaleFactor();
        double dx = mx - cx, dy = my - cy;
        double ang = Math.toDegrees(Math.atan2(dy, dx));
        if (ang < 0) ang += 360;
        int sec = (int) ((ang / 360.0) * n);
        selected = (dx * dx + dy * dy < r * r * 4) ? sec : -1;

        // рисуем секторы
        for (int i = 0; i < n; i++) {
            double a0 = (i * 360.0 / n) - 90;
            double a1 = ((i + 1) * 360.0 / n) - 90;
            int col = (i == selected) ? 0x88FFFFFF : 0x44000000;
            // аппроксимация сектора прямоугольником-меткой
            double mid = (a0 + a1) / 2;
            int lx = cx + (int) (Math.cos(Math.toRadians(mid)) * r * 0.6);
            int ly = cy + (int) (Math.sin(Math.toRadians(mid)) * r * 0.6);
            ctx.fill(lx - 12, ly - 12, lx + 12, ly + 12, col);
            if (showLabels.get()) {
                String label = (i < DEFAULT_ITEMS.length) ? DEFAULT_ITEMS[i] : ("#" + (i + 1));
                int w = mc.textRenderer.getWidth(label);
                ctx.drawTextWithShadow(mc.textRenderer, label, lx - w / 2, ly - 4, 0xFFFFFFFF);
            }
        }
        // центральный круг
        ctx.fill(cx - 6, cy - 6, cx + 6, cy + 6, 0xAA000000);
    }

    @Override
    public boolean isMovable() { return false; }
}