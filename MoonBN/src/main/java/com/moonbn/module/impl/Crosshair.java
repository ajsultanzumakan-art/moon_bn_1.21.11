package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Свой прицел: крест, точка или рамка; цвет темы, при наведении на цель краснеет. */
public class Crosshair extends Feature {
    private final NumberSetting style = number("style", "Вид (1 крест, 2 точка, 3 рамка)", 1, 1, 3, 1);
    private final NumberSetting size = number("size", "Размер", 5, 1, 14, 1);
    private final NumberSetting gap = number("gap", "Просвет в центре", 3, 0, 10, 1);
    private final NumberSetting thickness = number("thickness", "Толщина", 1, 1, 4, 1);
    private final NumberSetting color = number("color", "Цвет (1 тема, 2 белый, 3 зелёный, 4 голубой, 5 розовый)", 1, 1, 5, 1);
    private final BooleanSetting redOnTarget = bool("target", "Краснеет при наведении на цель", true);
    private final BooleanSetting outline = bool("outline", "Чёрная обводка", true);
    private final BooleanSetting hideVanilla = bool("hide", "Скрыть обычный прицел", true);

    public Crosshair() {
        super("crosshair", "Crosshair",
                "Заменяет обычный прицел: крест, точка или рамка, цвет и размер настраиваются. "
                        + "При наведении на цель прицел краснеет.",
                Category.VISUAL);
    }

    /** Нужно ли скрыть обычный прицел (вызывается из миксина). */
    public static boolean hidesVanilla() {
        Feature f = FeatureManager.get("crosshair");
        return f instanceof Crosshair c && c.isEnabled() && c.hideVanilla.get();
    }

    private int pickColor(MinecraftClient mc) {
        if (redOnTarget.get() && mc.targetedEntity != null) return 0xFFFF4455;
        return switch (color.getInt()) {
            case 2 -> 0xFFFFFFFF;
            case 3 -> 0xFF55FF77;
            case 4 -> 0xFF55CCFF;
            case 5 -> 0xFFFF6EC7;
            default -> Draw.ACCENT_TEXT;
        };
    }

    private static void rect(DrawContext c, int x1, int y1, int x2, int y2, int color, boolean outlined) {
        if (outlined) c.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xFF000000);
        c.fill(x1, y1, x2, y2, color);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.currentScreen != null) return;

        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int col = pickColor(mc);
        int s = size.getInt();
        int g = gap.getInt();
        int t = thickness.getInt();
        int half = t / 2;
        boolean o = outline.get();

        switch (style.getInt()) {
            case 2 -> rect(ctx, cx - s / 2, cy - s / 2, cx - s / 2 + Math.max(2, s), cy - s / 2 + Math.max(2, s), col, o);
            case 3 -> {
                int r = s + g;
                rect(ctx, cx - r, cy - r, cx + r + 1, cy - r + t, col, o);
                rect(ctx, cx - r, cy + r + 1 - t, cx + r + 1, cy + r + 1, col, o);
                rect(ctx, cx - r, cy - r, cx - r + t, cy + r + 1, col, o);
                rect(ctx, cx + r + 1 - t, cy - r, cx + r + 1, cy + r + 1, col, o);
            }
            default -> {
                rect(ctx, cx - g - s, cy - half, cx - g, cy - half + t, col, o);
                rect(ctx, cx + g + 1, cy - half, cx + g + 1 + s, cy - half + t, col, o);
                rect(ctx, cx - half, cy - g - s, cx - half + t, cy - g, col, o);
                rect(ctx, cx - half, cy + g + 1, cx - half + t, cy + g + 1 + s, col, o);
            }
        }
    }
}
