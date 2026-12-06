package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

import java.util.List;

/**
 * Общая основа панелей раздела Combat HUD: заголовок и строки (с необязательным значком предмета), положение, размер,
 * прозрачность и перетаскивание во вкладке «Перемещение». Пока открыто меню, показывается образец, чтобы панель можно было двигать.
 */
public abstract class HudPanel extends Feature {
    public record Line(String text, int color, ItemStack icon) {
        public Line(String text, int color) {
            this(text, color, null);
        }
    }

    protected final NumberSetting x;
    protected final NumberSetting y;
    protected final NumberSetting scale = number("scale", "Size", 1.0, 0.6, 2.5, 0.1);
    protected final NumberSetting opacity = number("opacity", "Background Opacity (%)", 70, 0, 100, 5);

    private int bx, by, bw, bh;
    private boolean has;

    protected HudPanel(String id, String name, String description, int defX, int defY) {
        super(id, name, description, Category.COMBAT_HUD);
        x = number("x", "Position X", defX, 0, 2000, 1);
        y = number("y", "Position Y", defY, 0, 1200, 1);
    }

    /** Строки панели. sample = true, когда открыто меню: верните образец, даже если данных нет. Пустой список скрывает панель. */
    protected abstract List<Line> lines(MinecraftClient mc, boolean sample);

    protected String title() {
        return getName();
    }

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return has ? new int[]{bx, by, bw, bh} : null;
    }

    @Override
    public void moveBy(int dx, int dy) {
        x.set(x.get() + dx);
        y.set(y.get() + dy);
    }

    @Override
    public void onHud(DrawContext ctx) {
        has = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        boolean menu = MenuScreen.isOpen();
        List<Line> list = lines(mc, menu);
        if (list == null || list.isEmpty()) return;

        String title = title();
        int w = mc.textRenderer.getWidth(title);
        boolean icons = false;
        for (Line l : list) {
            int lw = mc.textRenderer.getWidth(l.text()) + (l.icon() != null ? 12 : 0);
            w = Math.max(w, lw);
            if (l.icon() != null) icons = true;
        }
        w += 12;
        int rowH = icons ? 12 : 10;
        int h = 17 + list.size() * rowH;

        float s = (float) scale.get();
        Hw.begin(ctx, x.getInt(), y.getInt(), s);
        Draw.rounded(ctx, 0, 0, w, h, 5, Hw.background(opacity.getInt()));
        Draw.rounded(ctx, 0, 4, 2, h - 8, 1, Draw.ACCENT);
        ctx.drawTextWithShadow(mc.textRenderer, title, 6, 4, Draw.ACCENT_TEXT);
        int ty = 16;
        for (Line l : list) {
            int tx = 6;
            if (l.icon() != null) {
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate((float) tx, (float) (ty - 1));
                ctx.getMatrices().scale(0.7f, 0.7f);
                ctx.drawItem(l.icon(), 0, 0);
                ctx.getMatrices().popMatrix();
                tx += 12;
            }
            ctx.drawTextWithShadow(mc.textRenderer, l.text(), tx, ty, l.color());
            ty += rowH;
        }
        Hw.end(ctx);
        bx = x.getInt();
        by = y.getInt();
        bw = (int) (w * s);
        bh = (int) (h * s);
        has = true;
    }
}
