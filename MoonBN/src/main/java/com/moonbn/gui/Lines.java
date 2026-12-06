package com.moonbn.gui;

import net.minecraft.client.gui.DrawContext;

/** Вспомогательные функции для линий и цветов в экранных эффектах. */
public final class Lines {
    private Lines() {}

    /** Линия заданной толщины (1–3). */
    public static void thick(DrawContext c, int x1, int y1, int x2, int y2, int color, int thickness) {
        Draw.line(c, x1, y1, x2, y2, color);
        if (thickness >= 2) Draw.line(c, x1 + 1, y1, x2 + 1, y2, color);
        if (thickness >= 3) Draw.line(c, x1, y1 + 1, x2, y2 + 1, color);
    }

    /** Цвет из тона (0..1), насыщенности и яркости, alpha 0..255. */
    public static int hsv(float h, float s, float v, int alpha) {
        h = h - (float) Math.floor(h);
        float r = 0, g = 0, b = 0;
        int i = (int) (h * 6);
        float f = h * 6 - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.max(0, Math.min(255, alpha)) << 24) | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    /** Меняет прозрачность готового цвета, alpha 0..255. */
    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }
}
