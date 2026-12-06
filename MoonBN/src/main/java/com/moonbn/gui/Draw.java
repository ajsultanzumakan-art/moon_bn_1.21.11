package com.moonbn.gui;

import net.minecraft.client.gui.DrawContext;

/** Мелкие помощники для рисования интерфейса. */
public final class Draw {
    public static int ACCENT = 0xFF8B5CF6;
    public static int ACCENT_HOVER = 0xFF9D75F8;
    public static int ACCENT_TEXT = 0xFFB794FF;

    /** Цвета тем: фиолетовый, синий, голубой, зелёный, розовый, красный, оранжевый, жёлтый. */
    public static final int[] THEMES = {
            0xFF8B5CF6, 0xFF3B82F6, 0xFF22D3EE, 0xFF22C55E,
            0xFFEC4899, 0xFFEF4444, 0xFFF97316, 0xFFEAB308,
            0xFF14B8A6, 0xFFA3E635, 0xFF6366F1, 0xFF94A3B8
    };
    public static final String[] THEME_NAMES = {
            "фиолетовый", "синий", "голубой", "зелёный", "розовый", "красный", "оранжевый", "жёлтый", "бирюзовый", "лаймовый", "индиго", "графитовый"
    };

    /** Применить тему по номеру 1..8. */
    public static void setTheme(int index) {
        int base = THEMES[Math.max(0, Math.min(THEMES.length - 1, index - 1))];
        ACCENT = base;
        ACCENT_HOVER = mix(base, 0xFFFFFFFF, 0.15f);
        ACCENT_TEXT = mix(base, 0xFFFFFFFF, 0.40f);
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Линия из квадратиков 2x2 (для трассеров). */
    public static void line(DrawContext c, int x1, int y1, int x2, int y2, int color) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            c.fill(x1, y1, x1 + 1, y1 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i += 1) {
            int x = x1 + dx * i / steps;
            int y = y1 + dy * i / steps;
            c.fill(x, y, x + 1, y + 1, color);
        }
    }

    private Draw() {}

    /** Прямоугольник со скруглёнными углами (углы рисуются построчно). */
    public static void rounded(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    /** Переключатель 22x11 с плавным положением (t от 0 до 1). */
    public static void toggle(DrawContext c, int x, int y, float t) {
        rounded(c, x, y, 22, 11, 5, mix(0xFF3A3A4A, ACCENT, t));
        rounded(c, x + 2 + (int) (11 * t), y + 2, 7, 7, 3, 0xFFFFFFFF);
    }

    /** Мягкая тень вокруг прямоугольника. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int radius) {
        for (int i = 5; i >= 1; i--) {
            rounded(c, x - i, y - i + 2, w + i * 2, h + i * 2, radius + i, (0x0C * (6 - i) / 2) << 24);
        }
    }

    /** Переключатель 22x11. */
    public static void toggle(DrawContext c, int x, int y, boolean on) {
        rounded(c, x, y, 22, 11, 5, on ? ACCENT : 0xFF3A3A4A);
        rounded(c, x + (on ? 13 : 2), y + 2, 7, 7, 3, 0xFFFFFFFF);
    }
}
