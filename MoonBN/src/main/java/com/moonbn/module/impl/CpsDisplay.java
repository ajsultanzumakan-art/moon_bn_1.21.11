package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Показывает, сколько раз в секунду ты нажимаешь левую и правую кнопки мыши. */
public class CpsDisplay extends Feature {
    private final NumberSetting x = number("x", "Положение по горизонтали", 6, 0, 2000, 1);
    private final NumberSetting y = number("y", "Положение по вертикали", 120, 0, 1200, 1);
    private final NumberSetting scale = number("scale", "Размер", 1.0, 0.6, 2.5, 0.1);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (процентов)", 70, 0, 100, 5);
    private final BooleanSetting right = bool("right", "Показывать правую кнопку", true);

    private int bx, by, bw, bh;
    private boolean has;

    public CpsDisplay() {
        super("cpsdisplay", "CPS", "Клики в секунду для левой и правой кнопок мыши. Перетаскивается во вкладке «Перемещение».", Category.VISUAL);
    }

    @Override public boolean isMovable() { return true; }
    @Override public int[] getHudBounds() { return has ? new int[]{bx, by, bw, bh} : null; }
    @Override public void moveBy(int dx, int dy) { x.set(x.get() + dx); y.set(y.get() + dy); }

    @Override
    public void onHud(DrawContext ctx) {
        has = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        String text = "CPS  " + Clicks.left() + (right.get() ? " | " + Clicks.right() : "");
        float s = (float) scale.get();
        int w = mc.textRenderer.getWidth(text) + 12;
        int h = 17;
        Hw.begin(ctx, x.getInt(), y.getInt(), s);
        Draw.rounded(ctx, 0, 0, w, h, 5, Hw.background(opacity.getInt()));
        ctx.drawTextWithShadow(mc.textRenderer, text, 6, 5, 0xFFFFFFFF);
        Hw.end(ctx);
        bx = x.getInt(); by = y.getInt(); bw = (int) (w * s); bh = (int) (h * s);
        has = true;
    }
}
