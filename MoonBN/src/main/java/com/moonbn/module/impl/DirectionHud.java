package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** Компас: полоса сверху экрана со сторонами света, которая двигается при повороте. */
public class DirectionHud extends Feature {
    private static final String[] NAMES = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};

    private final NumberSetting width = number("width", "Ширина полосы", 220, 100, 500, 10);
    private final NumberSetting top = number("top", "Отступ сверху", 6, 0, 200, 1);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (процентов)", 60, 0, 100, 5);

    public DirectionHud() {
        super("directionhud", "Compass",
                "Полоса со сторонами света сверху экрана (Ю, З, С, В и промежуточные) и числом градусов. Двигается при повороте.",
                Category.VISUAL);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        int w = width.getInt();
        int cx = mc.getWindow().getScaledWidth() / 2;
        int left = cx - w / 2;
        int y = top.getInt();
        float yaw = MathHelper.wrapDegrees(mc.player.getYaw());
        int bg = ((int) (opacity.get() * 255 / 100) << 24) | 0x0E0E16;
        Draw.rounded(ctx, left, y, w, 16, 5, bg);

        ctx.enableScissor(left, y, left + w, y + 16);
        double perDeg = w / 180.0; // в полосе видно 180 градусов
        for (int i = 0; i < 8; i++) {
            double diff = MathHelper.wrapDegrees(i * 45.0 - yaw);
            if (Math.abs(diff) > 95) continue;
            int px = (int) (cx - diff * perDeg);
            boolean main = i % 2 == 0;
            String label = NAMES[i];
            ctx.drawTextWithShadow(mc.textRenderer, label, px - mc.textRenderer.getWidth(label) / 2, y + 4, main ? Draw.ACCENT_TEXT : 0xFF9096A8);
        }
        ctx.disableScissor();
        ctx.fill(cx - 1, y + 14, cx + 1, y + 16, Draw.ACCENT);
        String deg = String.valueOf(Math.round(MathHelper.wrapDegrees(yaw + 180.0f) + 180.0f) % 360);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, deg, cx, y + 18, 0xFFFFFFFF);
    }
}
