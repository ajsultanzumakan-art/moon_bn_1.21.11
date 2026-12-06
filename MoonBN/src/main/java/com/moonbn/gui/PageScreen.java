package com.moonbn.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Общая основа окон Moon BN (аккаунты, скрипты, конфиги, автопокупка): список слева, пояснения справа,
 * поле ввода и кнопки внизу. Всё рисуется в стиле меню и работает в главном меню без входа в мир.
 */
public abstract class PageScreen extends Screen {
    private static final int PANEL = 0xFF101018;
    private static final int BORDER = 0xFF2A2A38;
    private static final int CARD = 0xFF1C1C28;
    private static final int CARD_HOVER = 0xFF252536;
    private static final int FIELD = 0xFF0E0E16;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int DIM = 0xFF9096A8;
    private static final int RED = 0xFFFF5566;
    private static final int GREEN = 0xFF55FF77;

    /** Строка списка. */
    public static final class Item {
        public final String title;
        public final String sub;
        public final int color;

        public Item(String title, String sub, int color) {
            this.title = title;
            this.sub = sub;
            this.color = color;
        }
    }

    /** Кнопка внизу окна. */
    public static final class Btn {
        public final String label;
        public final Runnable action;
        public final boolean danger;

        public Btn(String label, Runnable action) {
            this(label, action, false);
        }

        public Btn(String label, Runnable action, boolean danger) {
            this.label = label;
            this.action = action;
            this.danger = danger;
        }
    }

    protected final Screen parent;
    protected int selected = -1;
    protected String input = "";
    protected boolean focused;
    private String status = "";
    private long statusAt;
    private boolean statusOk = true;
    private double scroll;

    private int px, py, pw, ph;

    protected PageScreen(Screen parent, String title) {
        super(Text.literal(title));
        this.parent = parent;
    }

    protected abstract String heading();

    protected abstract String hint();

    protected abstract List<Item> items();

    protected abstract List<Btn> buttons();

    protected List<String> info() {
        return List.of();
    }

    protected void ok(String text) {
        status = text;
        statusOk = true;
        statusAt = System.currentTimeMillis();
    }

    protected void fail(String text) {
        status = text;
        statusOk = false;
        statusAt = System.currentTimeMillis();
    }

    /** Введённый текст (без пробелов по краям). */
    protected String text() {
        return input.trim();
    }

    protected void back() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    protected void init() {
        pw = Math.min(560, width - 16);
        ph = Math.min(340, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void close() {
        back();
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- раскладка ----------

    private int btnW() {
        return 84;
    }

    private int btnRows(int count) {
        int perRow = Math.max(1, (pw - 24 + 4) / (btnW() + 4));
        return (count + perRow - 1) / perRow;
    }

    private int bottomHeight(int count) {
        return 26 + btnRows(count) * 20 + 4;
    }

    private int listTop() {
        return py + 42;
    }

    private int listBottom(int count) {
        return py + ph - bottomHeight(count) - 4;
    }

    private int listWidth(boolean hasInfo) {
        return hasInfo ? (pw - 24) * 55 / 100 : pw - 24;
    }

    private int rowH() {
        return 28;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        Anim.frame();
        c.fill(0, 0, width, height, 0xB0000000);
        Draw.shadow(c, px, py, pw, ph, 10);
        Draw.rounded(c, px, py, pw, ph, 10, Draw.mix(BORDER, Draw.ACCENT, 0.25f));
        Draw.rounded(c, px + 1, py + 1, pw - 2, ph - 2, 9, PANEL);
        Draw.rounded(c, px + 12, py + 1, pw - 24, 2, 1, Draw.ACCENT);

        c.getMatrices().pushMatrix();
        c.getMatrices().scale(1.4f, 1.4f);
        c.drawTextWithShadow(textRenderer, heading(), (int) ((px + 12) / 1.4f), (int) ((py + 12) / 1.4f), TEXT);
        c.getMatrices().popMatrix();
        Draw.rounded(c, px + 12, py + 33, 26, 2, 1, Draw.ACCENT);

        List<Item> items = items();
        List<Btn> btns = buttons();
        List<String> info = info();
        boolean hasInfo = !info.isEmpty();
        if (selected >= items.size()) selected = items.size() - 1;

        int left = px + 12;
        int top = listTop();
        int bottom = listBottom(btns.size());
        int lw = listWidth(hasInfo);
        int view = bottom - top;
        int total = items.size() * rowH();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - view)));

        c.enableScissor(left, top, left + lw, bottom);
        int y = top - (int) scroll;
        for (int i = 0; i < items.size(); i++, y += rowH()) {
            if (y + rowH() < top || y > bottom) continue;
            Item it = items.get(i);
            boolean sel = i == selected;
            boolean hover = in(mx, my, left, y, lw - 8, rowH() - 2) && my >= top && my < bottom;
            Draw.rounded(c, left, y, lw - 8, rowH() - 2, 6, sel ? Draw.mix(CARD, Draw.ACCENT, 0.35f) : (hover ? CARD_HOVER : CARD));
            if (it.color != 0) Draw.rounded(c, left + 1, y + 6, 3, rowH() - 14, 1, it.color);
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(it.title, lw - 28), left + 10, y + 4, TEXT);
            if (it.sub != null && !it.sub.isEmpty()) {
                c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(it.sub, lw - 28), left + 10, y + 15, DIM);
            }
        }
        c.disableScissor();
        if (items.isEmpty()) c.drawTextWithShadow(textRenderer, "Список пуст.", left + 6, top + 6, DIM);
        if (total > view) {
            int barX = left + lw - 6;
            Draw.rounded(c, barX, top, 4, view, 2, FIELD);
            int thumb = Math.max(14, view * view / total);
            int thumbY = top + (int) ((view - thumb) * (scroll / (total - view)));
            Draw.rounded(c, barX, thumbY, 4, thumb, 2, Draw.ACCENT);
        }

        if (hasInfo) {
            int ix = left + lw + 4;
            int iw = pw - 24 - lw - 4;
            Draw.rounded(c, ix, top, iw, view, 6, CARD);
            int iy = top + 6;
            for (String line : info) {
                for (net.minecraft.text.OrderedText part : textRenderer.wrapLines(Text.literal(line), iw - 12)) {
                    if (iy > bottom - 10) break;
                    c.drawTextWithShadow(textRenderer, part, ix + 6, iy, line.startsWith("!") ? RED : TEXT);
                    iy += 10;
                }
                iy += 2;
            }
        }

        // поле ввода
        int fy = py + ph - bottomHeight(btns.size()) + 2;
        int fw = pw - 24;
        Draw.rounded(c, left, fy, fw, 18, 5, focused ? Draw.ACCENT : BORDER);
        Draw.rounded(c, left + 1, fy + 1, fw - 2, 16, 4, FIELD);
        boolean caret = focused && (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = input.isEmpty() && !focused ? hint() : input + (caret ? "_" : "");
        c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(shown, fw - 12), left + 6, fy + 5, input.isEmpty() ? DIM : TEXT);

        // кнопки
        int perRow = Math.max(1, (pw - 24 + 4) / (btnW() + 4));
        for (int i = 0; i < btns.size(); i++) {
            int bx = left + (i % perRow) * (btnW() + 4);
            int by = fy + 22 + (i / perRow) * 20;
            Btn b = btns.get(i);
            boolean hover = in(mx, my, bx, by, btnW(), 16);
            int base = b.danger ? 0xFF6A2A36 : Draw.ACCENT;
            int hov = b.danger ? 0xFF8A2A3A : Draw.ACCENT_HOVER;
            Draw.rounded(c, bx, by, btnW(), 16, 4, hover ? hov : base);
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(b.label, btnW() - 6),
                    bx + (btnW() - Math.min(textRenderer.getWidth(b.label), btnW() - 6)) / 2, by + 4, TEXT);
        }

        if (!status.isEmpty() && System.currentTimeMillis() - statusAt < 5000) {
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(status, pw - 150),
                    px + pw - 12 - Math.min(textRenderer.getWidth(status), pw - 150), py + 14, statusOk ? GREEN : RED);
        }
    }

        public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX, my = (int) mouseY;
        List<Btn> btns = buttons();
        List<Item> items = items();
        boolean hasInfo = !info().isEmpty();
        int left = px + 12;
        int fy = py + ph - bottomHeight(btns.size()) + 2;
        int fw = pw - 24;

        focused = false;
        if (in(mx, my, left, fy, fw, 18)) {
            focused = true;
            return true;
        }
        int perRow = Math.max(1, (pw - 24 + 4) / (btnW() + 4));
        for (int i = 0; i < btns.size(); i++) {
            int bx = left + (i % perRow) * (btnW() + 4);
            int by = fy + 22 + (i / perRow) * 20;
            if (in(mx, my, bx, by, btnW(), 16)) {
                try {
                    btns.get(i).action.run();
                } catch (Throwable t) {
                    fail("Ошибка: " + t.getMessage());
                }
                return true;
            }
        }
        int top = listTop();
        int bottom = listBottom(btns.size());
        int lw = listWidth(hasInfo);
        if (in(mx, my, left, top, lw, bottom - top)) {
            int idx = (int) ((my - top + scroll) / rowH());
            if (idx >= 0 && idx < items.size()) {
                selected = idx;
                onSelect();
            }
            return true;
        }
        return false;
    }

    protected void onSelect() {
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= verticalAmount * 14;
        return true;
    }

        public boolean charTyped(char chr, int modifiers) {
        if (focused) {
            if (chr >= 32 && chr != 127 && input.length() < 200) input += chr;
            return true;
        }
        return false;
    }

        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                focused = false;
            } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!input.isEmpty()) input = input.substring(0, input.length() - 1);
            } else if (keyCode == GLFW.GLFW_KEY_V && ((modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) && client != null) {
                String clip = client.keyboard.getClipboard();
                if (clip != null) {
                    String joined = input + clip.replace("\n", " ").replace("\r", "");
                    input = joined.substring(0, Math.min(200, joined.length()));
                }
            }
            return true;
        }
        return false;
    }

    protected static List<Item> list() {
        return new ArrayList<>();
    }

    // --- 1.21.11 input API adapters ---
    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        return mouseClicked(click.x(), click.y(), click.button());
    }
    @Override
    public boolean charTyped(net.minecraft.client.input.CharInput input) {
        boolean r = false;
        for (char ch : Character.toChars(input.codepoint())) r |= charTyped(ch, input.modifiers());
        return r;
    }
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        return keyPressed(input.key(), input.scancode(), input.modifiers());
    }
}
