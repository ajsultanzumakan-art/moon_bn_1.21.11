package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

/** Показывает нажатые клавиши движения, пробел и кнопки мыши с CPS. */
public class KeyStrokes extends Feature {
    private final NumberSetting x = number("x", "Положение по горизонтали", 6, 0, 2000, 1);
    private final NumberSetting y = number("y", "Положение по вертикали", 150, 0, 1200, 1);
    private final NumberSetting scale = number("scale", "Размер", 1.0, 0.6, 2.5, 0.1);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (процентов)", 60, 0, 100, 5);
    private final BooleanSetting space = bool("space", "Показывать пробел", true);
    private final BooleanSetting mouse = bool("mouse", "Показывать мышь и CPS", true);

    private int bx, by, bw, bh;
    private boolean has;

    public KeyStrokes() {
        super("keystrokes", "Key Strokes", "Нажатые W A S D, пробел и кнопки мыши с CPS. Перетаскивается во вкладке «Перемещение».", Category.VISUAL);
    }

    @Override public boolean isMovable() { return true; }
    @Override public int[] getHudBounds() { return has ? new int[]{bx, by, bw, bh} : null; }
    @Override public void moveBy(int dx, int dy) { x.set(x.get() + dx); y.set(y.get() + dy); }

    private void key(DrawContext ctx, MinecraftClient mc, int kx, int ky, int kw, int kh, String label, boolean down) {
        int bg = down ? (Draw.ACCENT & 0x00FFFFFF) | 0xE0000000 : Hw.background(opacity.getInt());
        Draw.rounded(ctx, kx, ky, kw, kh, 4, bg);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, kx + kw / 2, ky + (kh - 8) / 2 + 1, 0xFFFFFFFF);
    }

    private static boolean down(KeyBinding k) {
        return k.isPressed();
    }

    @Override
    public void onHud(DrawContext ctx) {
        has = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options == null) return;
        float s = (float) scale.get();
        int k = 22, g = 2;
        Hw.begin(ctx, x.getInt(), y.getInt(), s);
        key(ctx, mc, k + g, 0, k, k, "W", down(mc.options.forwardKey));
        key(ctx, mc, 0, k + g, k, k, "A", down(mc.options.leftKey));
        key(ctx, mc, k + g, k + g, k, k, "S", down(mc.options.backKey));
        key(ctx, mc, (k + g) * 2, k + g, k, k, "D", down(mc.options.rightKey));
        int h = (k + g) * 2 - g;
        int w = (k + g) * 3 - g;
        if (space.get()) {
            key(ctx, mc, 0, h + g, w, 14, "SPACE", down(mc.options.jumpKey));
            h += g + 14;
        }
        if (mouse.get()) {
            int mw = (w - g) / 2;
            key(ctx, mc, 0, h + g, mw, 20, "ЛКМ " + Clicks.left(), down(mc.options.attackKey));
            key(ctx, mc, mw + g, h + g, w - mw - g, 20, "ПКМ " + Clicks.right(), down(mc.options.useKey));
            h += g + 20;
        }
        Hw.end(ctx);
        bx = x.getInt(); by = y.getInt(); bw = (int) (w * s); bh = (int) (h * s);
        has = true;
    }
}
