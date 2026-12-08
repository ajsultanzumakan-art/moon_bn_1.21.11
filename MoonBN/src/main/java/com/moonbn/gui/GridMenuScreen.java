package com.moonbn.gui;

import com.moonbn.MoonBn;
import com.moonbn.config.Config;
import com.moonbn.config.ExtraData;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Компактное меню Moon BN: узкие колонки Combat, Movement, Visuals, Player, Miscellaneous в одной плавающей панели.
 * Панель двигается за верхнюю ручку (и кнопками ▲▼). Настройки каждого модуля открываются в своём окне:
 * окон может быть сколько угодно, каждое двигается за заголовок, и все положения сохраняются.
 * ЛКМ по модулю включает его, клик по «···» или ПКМ (долгое нажатие на телефоне) открывает его окно.
 */
public class GridMenuScreen extends Screen {
    private static final String[] TITLES = {"Combat", "Movement", "Visuals", "Player", "Combat HUD", "Miscellaneous"};

    private static final int MOON_ACCENT = 0xFF8B5CF6;
    private static final int MOON_ACCENT_HOVER = 0xFF9D75F8;
    private static final int MOON_ACCENT_TEXT = 0xFFB794FF;
    private static final int MENU_BG = 0xF0111016;
    private static final int MENU_BORDER = 0x30FFFFFF;
    private static final int COL_BG = 0xED110E14;
    private static final int COL_BORDER = 0x12FFFFFF;
    private static final int MOD_BG = 0x0BFFFFFF;
    private static final int MOD_ACTIVE = 0xE863384F;
    private static final int MOD_ACTIVE_BORDER = 0xFFA65D83;
    private static final int MOD_BORDER = 0x0BFFFFFF;
    private static final int DOTS = 0xFFA99AAA;
    private static final int WIN_BG = 0xF519151C;
    private static final int WIN_BORDER = 0x25FFFFFF;
    private static final int BADGE = 0xFF713D5B;
    private static final int RANGE = 0xFFAE527E;
    private static final int PICK_ON = 0xFF743B5A;
    private static final int TEXT = 0xFFDDDDDD;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int CARD_BG = 0x20FFFFFF;
    private static final int CARD_BORDER = 0x30FFFFFF;
    private static final int CARD_HOVER = 0x30FFFFFF;

    private static final int COLS = 6;
    private static final int ITEM_H = 17;
    private static final int ITEM_GAP = 2;
    private static final int PAD = 8;
    private static final int GAP = 5;
    private static final int PANEL_HEAD = 24;

    private static final List<String> OPEN_IDS = new ArrayList<>();

    private static final class Item {
        final Feature feature;
        final String label;
        final Runnable link;

        Item(Feature feature, String label, Runnable link) {
            this.feature = feature;
            this.label = label;
            this.link = link;
        }
    }

    private static final class Row {
        static final int ENABLED = 0, BIND = 1, DESC = 2, BOOL = 3, NUM = 4, RESET = 5;
        final int type;
        final Setting setting;
        final int height;
        List<OrderedText> lines;

        Row(int type, Setting setting, int height) {
            this.type = type;
            this.setting = setting;
            this.height = height;
        }
    }

    /** Отдельное окно настроек модуля со своим положением и прокруткой. */
    private static final class Panel {
        final Feature f;
        int x, y, w = 240, h = 100;
        float scroll;
        float vel;
        boolean closing;

        Panel(Feature f, int x, int y) {
            this.f = f;
            this.x = x;
            this.y = y;
        }

        int bodyTop() {
            return y + PANEL_HEAD;
        }

        int bodyBottom() {
            return y + h - 4;
        }

        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    @SuppressWarnings("unchecked")
    private final List<Item>[] cols = new List[COLS];
    private final float[] scroll = new float[COLS];
    private final float[] vel = new float[COLS];
    private final int[] visibleCount = new int[COLS];
    private final List<Panel> panels = new ArrayList<>();

    private String search = "";
    private boolean searchFocused;
    private boolean closing;

    private Feature listening;
    private NumberSetting dragging;
    private int dragX, dragW;
    private Panel dragPanel;
    private int dragOffX, dragOffY;
    private boolean menuDrag;
    private int menuOffX, menuOffY;
    private int barDrag = -1;

    private Runnable pending;
    private int pendingRegion = -1; // 0-4 колонка, 5 окно
    private Panel pendingPanel;
    private double pressY;
    private boolean moved;
    private boolean pressing;

    // геометрия главной панели
    private int margin = 8, colW, mx0, my0, mw, mh, searchY, colTop, colBottom;

    public GridMenuScreen() {
        super(Text.literal("moon_bn"));
    }

    public static boolean isOpen() {
        return MinecraftClient.getInstance().currentScreen instanceof GridMenuScreen;
    }

    /** В какую из пяти колонок попадает функция. */
    static int column(Feature f) {
        switch (f.getId()) {
            case "autoeat", "autoarmor", "antiafk", "autorespawn", "autotool", "freecam", "cheststealer",
                 "deathcoords", "durabilityalert", "lowhealth", "autoleave", "autoaccept":
                return 3;
            case "autocommand", "autogg", "automessage", "chathelper", "staffonline", "theme", "notifications",
                 "keybinds", "configauto":
                return 5;
            default:
                break;
        }
        switch (f.getCategory()) {
            case COMBAT:
                return 0;
            case MOVEMENT:
                return 1;
            case VISUAL:
                return 2;
            case PVE:
                return 3;
            case COMBAT_HUD:
                return 4;
            default:
                return 5;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        saveLayout();
        Config.save();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    protected void init() {
        for (int i = 0; i < COLS; i++) cols[i] = new ArrayList<>();
        for (Feature f : FeatureManager.all()) cols[column(f)].add(new Item(f, f.getName(), null));
        for (int i = 0; i < COLS; i++) cols[i].sort(Comparator.comparing(it -> it.label.toLowerCase(Locale.ROOT)));
        MinecraftClient mc = MinecraftClient.getInstance();
        Screen self = this;
        addLink("Config Manager", () -> mc.setScreen(new ConfigScreen(self)));
        addLink("Friend List", () -> mc.setScreen(new MenuScreen("FRIENDS")));
        addLink("Keybinds", () -> mc.setScreen(new MenuScreen("BINDS")));
        addLink("Профили", () -> mc.setScreen(new MenuScreen("PROFILES")));
        addLink("Игроки", () -> mc.setScreen(new MenuScreen("PLAYERS")));
        addLink("Аккаунты", () -> mc.setScreen(new AccountScreen(self)));
        addLink("Скрипты", () -> mc.setScreen(new ScriptScreen(self)));
        addLink("Макросы", () -> mc.setScreen(new ScriptScreen(self, ScriptScreen.Kind.MACROS)));
        addLink("Команды", () -> mc.setScreen(new ScriptScreen(self, ScriptScreen.Kind.COMMANDS)));
        addLink("Быстрые настройки", () -> mc.setScreen(new QuickScreen(self)));
        addLink("Сервера", () -> mc.setScreen(new ServerScreen(self)));
        addLink("Сессии", () -> mc.setScreen(new SessionScreen(self)));
        addLink("Moon Cloud", () -> mc.setScreen(new CloudScreen(self)));
        addLink("Moon Store", () -> mc.setScreen(new StoreScreen(self)));
        addLink("Закупка ХВ", () -> mc.setScreen(new BuyScreen(self)));
        addLink("Перемещение HUD", () -> mc.setScreen(new MenuScreen("HUD")));
        addLink("Все системы", () -> mc.setScreen(new MenuScreen("MORE")));

        // окна, которые были открыты до закрытия меню, возвращаются на свои места
        panels.clear();
        for (String id : new ArrayList<>(OPEN_IDS)) {
            Feature f = FeatureManager.get(id);
            if (f != null) openPanel(f, false);
        }
    }

    private void addLink(String label, Runnable r) {
        cols[COLS - 1].add(new Item(null, label, r));
    }

    // ---------- помощники ----------

    private static int alpha(int color, float f) {
        int a = (int) (((color >>> 24) & 255) * Math.max(0f, Math.min(1f, f)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    private static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (int) (((a >>> 24) & 255) * (1 - t) + ((b >>> 24) & 255) * t);
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (aa << 24) | (r << 16) | (g << 8) | bl;
    }

    private void text(DrawContext c, String s, int x, int y, int color) {
        if (((color >>> 24) & 255) < 8) return;
        c.drawTextWithShadow(textRenderer, s, x, y, color);
    }

    private String fit(String s, int w) {
        if (textRenderer.getWidth(s) <= w) return s;
        return textRenderer.trimToWidth(s, Math.max(0, w - textRenderer.getWidth("..."))) + "...";
    }

    private static String keyName(int key) {
        if (key < 0) return "Нет";
        String s = InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
        return s.length() > 9 ? s.substring(0, 9) : s;
    }

    private static String valueText(NumberSetting n) {
        return n.isInteger() ? String.valueOf(n.getInt()) : String.format(Locale.ROOT, "%.2f", n.get());
    }

    private boolean matches(Item it) {
        if (search.isEmpty()) return true;
        String q = search.toLowerCase(Locale.ROOT);
        if (it.label.toLowerCase(Locale.ROOT).contains(q)) return true;
        if (it.feature != null) {
            for (Setting s : it.feature.getSettings()) {
                if (s.getName().toLowerCase(Locale.ROOT).contains(q)) return true;
            }
        }
        return false;
    }

    private List<Item> visible(int col) {
        List<Item> list = new ArrayList<>();
        for (Item it : cols[col]) if (matches(it)) list.add(it);
        return list;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(Math.max(lo, hi), v));
    }

    // ---------- геометрия главной панели ----------

    private void layout() {
        margin = Math.max(4, Math.min(10, width / 40));
        colW = clamp((width - margin * 2 - PAD * 2 - GAP * (COLS - 1)) / COLS, 50, 96);
        mw = colW * COLS + GAP * (COLS - 1) + PAD * 2;
        mh = clamp((int) (height * 0.55f), 150, 260);
        mh = Math.min(mh, height - margin * 2);
        int defX = (width - mw) / 2;
        int defY = height - mh - margin;
        int x = ExtraData.menuX >= 0 ? ExtraData.menuX : defX;
        int y = ExtraData.menuY >= 0 ? ExtraData.menuY : defY;
        mx0 = clamp(x, 0, width - mw);
        my0 = clamp(y, 0, height - mh);
        searchY = my0 + 14;
        colTop = searchY + 22;
        colBottom = my0 + mh - PAD;
    }

    private int colX(int i) {
        return mx0 + PAD + i * (colW + GAP);
    }

    private int itemsTop() {
        return colTop + 18;
    }

    private int itemW(int col) {
        return colW - 8 - (maxScroll(col) > 0 ? 6 : 0);
    }

    private float maxScroll(int col) {
        int total = visibleCount[col] * (ITEM_H + ITEM_GAP);
        int view = colBottom - 4 - itemsTop();
        return Math.max(0, total - view);
    }

    private int[] barGeometry(int col) {
        int top = itemsTop(), view = colBottom - 3 - top;
        int total = visibleCount[col] * (ITEM_H + ITEM_GAP);
        int bh = Math.max(14, view * view / Math.max(1, total));
        float ms = Math.max(1f, maxScroll(col));
        return new int[]{top + (int) ((view - bh) * (scroll[col] / ms)), bh};
    }

    private void dragBar(int col, double my) {
        int[] bar = barGeometry(col);
        int top = itemsTop(), view = colBottom - 3 - top;
        double t = (my - top - bar[1] / 2.0) / Math.max(1, view - bar[1]);
        scroll[col] = (float) (Math.max(0, Math.min(1, t)) * maxScroll(col));
    }

    private int searchX() {
        return mx0 + PAD;
    }

    private int searchW() {
        return mw - PAD * 2 - 40;
    }

    private int btnX(int i) {
        return searchX() + searchW() + 4 + i * 19;
    }

    private boolean inMenu(double mx, double my) {
        return mx >= mx0 && mx < mx0 + mw && my >= my0 && my < my0 + mh;
    }

    private void saveLayout() {
        ExtraData.menuX = mx0;
        ExtraData.menuY = my0;
        for (Panel p : panels) ExtraData.PANELS.put(p.f.getId(), new int[]{p.x, p.y});
        ExtraData.save();
    }

    // ---------- окна настроек ----------

    private List<Row> buildRows(Feature f, int w) {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(Row.ENABLED, null, 20));
        rows.add(new Row(Row.BIND, null, 20));
        List<OrderedText> lines = textRenderer.wrapLines(Text.literal(f.getDescription()), w - 20);
        Row d = new Row(Row.DESC, null, lines.size() * 10 + 6);
        d.lines = lines;
        rows.add(d);
        for (Setting s : f.getSettings()) {
            if (s instanceof BooleanSetting) rows.add(new Row(Row.BOOL, s, 20));
            else if (s instanceof NumberSetting) rows.add(new Row(Row.NUM, s, 30));
        }
        if (!f.getSettings().isEmpty()) rows.add(new Row(Row.RESET, null, 22));
        return rows;
    }

    private void layoutPanel(Panel p) {
        p.w = Math.min(240, width - 12);
        int body = 0;
        for (Row r : buildRows(p.f, p.w)) body += r.height;
        p.h = Math.min(height - 12, PANEL_HEAD + body + 10);
        p.x = clamp(p.x, 0, width - p.w);
        p.y = clamp(p.y, 0, height - p.h);
    }

    private Panel panelOf(Feature f) {
        for (Panel p : panels) if (p.f == f && !p.closing) return p;
        return null;
    }

    private void openPanel(Feature f, boolean remember) {
        Panel ex = panelOf(f);
        if (ex != null) {
            panels.remove(ex);
            panels.add(ex);
            return;
        }
        int[] saved = ExtraData.PANELS.get(f.getId());
        int n = panels.size();
        int x = saved != null ? saved[0] : 8 + 16 * n;
        int y = saved != null ? saved[1] : 28 + 16 * n;
        Panel p = new Panel(f, x, y);
        panels.add(p);
        layoutPanel(p);
        if (remember && !OPEN_IDS.contains(f.getId())) OPEN_IDS.add(f.getId());
        if (!remember && !OPEN_IDS.contains(f.getId())) OPEN_IDS.add(f.getId());
    }

    private void closePanel(Panel p) {
        p.closing = true;
        OPEN_IDS.remove(p.f.getId());
        ExtraData.PANELS.put(p.f.getId(), new int[]{p.x, p.y});
        if (listening == p.f) listening = null;
        saveLayout();
        Config.save();
    }

    private void bringToFront(Panel p) {
        panels.remove(p);
        panels.add(p);
    }

    private Panel panelAt(double mx, double my) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel p = panels.get(i);
            if (!p.closing && p.contains(mx, my)) return p;
        }
        return null;
    }

    // ---------- отрисовка ----------

    private void drawScene(DrawContext c, float open) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) {
            int h1 = (int) (height * 0.25f);
            c.fillGradient(0, 0, width, h1, 0xFF1C2434, 0xFF4A5260);
            c.fillGradient(0, h1, width, (int) (height * 0.55f), 0xFF4A5260, 0xFF142019);
            c.fillGradient(0, (int) (height * 0.55f), width, height, 0xFF142019, 0xFF08100C);
        } else {
            c.fill(0, 0, width, height, alpha(0x44000000, open));
        }
        String name = mc.getSession() != null ? mc.getSession().getUsername() : "player";
        String time = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        String[] tags = {name, mc.getCurrentFps() + " fps", time + " time"};
        int x = 8;
        for (String t : tags) {
            int w = textRenderer.getWidth(t) + 10;
            Draw.rounded(c, x, 8, w, 14, 6, 0xE008090B);
            text(c, t, x + 5, 11, WHITE);
            x += w + 4;
        }
        String brand = "MOON BN";
        int bw = 0;
        for (int i = 0; i < brand.length(); i++) bw += textRenderer.getWidth(String.valueOf(brand.charAt(i))) + 2;
        int bx = width - 10 - bw;
        for (int i = 0; i < brand.length(); i++) {
            String ch = String.valueOf(brand.charAt(i));
            text(c, ch, bx, 11, WHITE);
            bx += textRenderer.getWidth(ch) + 2;
        }
        long t = System.currentTimeMillis();
        for (int i = 0; i < 35; i++) {
            double r1 = frac(i * 0.6180339), r2 = frac(i * 0.4142135), r3 = frac(i * 0.7320508);
            double dur = 8000 + r2 * 13000;
            double p = ((t / dur) + r3) % 1.0;
            int fx = (int) (r1 * width + p * 35) % Math.max(1, width);
            int fy = (int) (p * (height + 30)) - 30;
            int s = r2 > 0.6 ? 2 : 1;
            c.fill(fx, fy, fx + s, fy + s, 0xB0BDEFFF);
        }
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private void drawArrow(DrawContext c, int x, int y, boolean up, boolean hover) {
        Draw.rounded(c, x, y, 17, 16, 4, hover ? MOD_ACTIVE_BORDER : MOD_ACTIVE);
        int cx = x + 8;
        for (int i = 0; i < COLS; i++) {
            int yy = up ? y + 5 + i : y + 10 - i;
            c.fill(cx - i, yy, cx + i + 1, yy + 1, WHITE);
        }
    }

    private void kinetic() {
        if (pressing) return;
        for (int i = 0; i < COLS; i++) {
            if (Math.abs(vel[i]) < 0.3f) {
                vel[i] = 0f;
                continue;
            }
            scroll[i] += vel[i];
            vel[i] *= 0.93f;
        }
        for (Panel p : panels) {
            if (Math.abs(p.vel) < 0.3f) {
                p.vel = 0f;
                continue;
            }
            p.scroll += p.vel;
            p.vel *= 0.93f;
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        Anim.frame();
        layout();
        kinetic();
        float open = Anim.to("gm_open", closing ? 0f : 1f, 10f);
        drawScene(c, open);
        c.createNewRootLayer();

        float slide = (1f - open) * (height - my0 + 10);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(0f, slide);
        int my2 = (int) (my - slide);

        Draw.shadow(c, mx0, my0, mw, mh, 8);
        Draw.rounded(c, mx0, my0, mw, mh, 8, MENU_BORDER);
        Draw.rounded(c, mx0 + 1, my0 + 1, mw - 2, mh - 2, 7, MENU_BG);
        // ручка: потяните панель за верхнюю часть, чтобы переместить её
        Draw.rounded(c, mx0 + mw / 2 - 16, my0 + 4, 32, 3, 1, menuDrag ? 0xFFFFFFFF : 0x90FFFFFF);

        int sx = searchX(), sw = searchW();
        Draw.rounded(c, sx, searchY, sw, 16, 4, 0xFF09080B);
        Draw.rounded(c, sx, searchY, sw, 1, 0, searchFocused ? 0x66FFFFFF : 0x20FFFFFF);
        if (search.isEmpty() && !searchFocused) text(c, "Поиск функций...", sx + 6, searchY + 4, 0xFF777777);
        else {
            boolean caret = searchFocused && (System.currentTimeMillis() / 500) % 2 == 0;
            text(c, fit(search, sw - 14) + (caret ? "_" : ""), sx + 6, searchY + 4, WHITE);
        }
        for (int i = 0; i < 2; i++) {
            int bx = btnX(i);
            drawArrow(c, bx, searchY, i == 0, mx >= bx && mx < bx + 17 && my2 >= searchY && my2 < searchY + 16);
        }
        for (int i = 0; i < COLS; i++) drawColumn(c, i, mx, my2);
        c.getMatrices().popMatrix();
        c.createNewRootLayer();

        // окна настроек: каждое рисуется отдельным слоем, порядок = порядок нажатия
        Iterator<Panel> it = panels.iterator();
        List<Panel> snapshot = new ArrayList<>(panels);
        for (Panel p : snapshot) {
            float a = Anim.to("gp_" + p.f.getId(), p.closing ? 0f : 1f, 13f);
            if (p.closing && a <= 0.02f) {
                panels.remove(p);
                continue;
            }
            drawPanel(c, p, mx, my, a);
            c.createNewRootLayer();
        }
    }

    private void drawColumn(DrawContext c, int i, int mx, int my) {
        int x = colX(i);
        int h = colBottom - colTop;
        Draw.rounded(c, x, colTop, colW, h, 5, COL_BORDER);
        Draw.rounded(c, x + 1, colTop + 1, colW - 2, h - 2, 5, COL_BG);
        String title = TITLES[i];
        text(c, fit(title, colW - 4), x + (colW - Math.min(colW - 4, textRenderer.getWidth(title))) / 2, colTop + 5, 0xFFEEEEEE);

        List<Item> list = visible(i);
        visibleCount[i] = list.size();
        scroll[i] = Math.max(0, Math.min(maxScroll(i), scroll[i]));
        int top = itemsTop();
        int bottom = colBottom - 3;
        c.enableScissor(x + 1, top, x + colW - 1, bottom);
        int ix = x + 4, iw = itemW(i);
        boolean covered = false;
        for (int n = 0; n < list.size(); n++) {
            int iy = top + n * (ITEM_H + ITEM_GAP) - (int) scroll[i];
            if (iy + ITEM_H < top || iy > bottom) continue;
            Item it = list.get(n);
            covered = panelAt(mx, my) != null;
            boolean hover = !covered && mx >= ix && mx < ix + iw && my >= iy && my < iy + ITEM_H && my >= top && my < bottom;
            boolean on = it.feature != null && it.feature.isEnabled();
            boolean sel = it.feature != null && panelOf(it.feature) != null;
            String key = (it.feature != null ? it.feature.getId() : it.label);
            float h1 = Anim.to("gh" + key, hover ? 1f : 0f, 16f);
            float e1 = Anim.to("ge" + key, on ? 1f : 0f, 12f);
            float k = Math.max(h1 * 0.85f, e1);
            int bg = lerp(MOD_BG, MOD_ACTIVE, k);
            int border = lerp(MOD_BORDER, MOD_ACTIVE_BORDER, Math.max(h1, e1 * 0.7f));
            if (sel) border = 0xFFFFFFFF;
            Draw.rounded(c, ix, iy, iw, ITEM_H, 4, border);
            Draw.rounded(c, ix + 1, iy + 1, iw - 2, ITEM_H - 2, 3, bg);
            int tc = it.link != null ? lerp(0xFFB9A8C4, WHITE, h1) : lerp(TEXT, WHITE, Math.max(e1, h1));
            boolean dots = it.feature != null;
            int tw = iw - 8 - (dots ? 16 : 0);
            text(c, fit(it.label, tw), ix + 4, iy + 5, tc);
            if (dots) text(c, "···", ix + iw - 4 - textRenderer.getWidth("···"), iy + 5, lerp(DOTS, WHITE, h1));
        }
        c.disableScissor();
        float ms = maxScroll(i);
        if (ms > 0) {
            int[] bar = barGeometry(i);
            int bx = x + colW - 7;
            Draw.rounded(c, bx, top, 4, bottom - top, 2, 0x22FFFFFF);
            Draw.rounded(c, bx, bar[0], 4, bar[1], 2, barDrag == i ? 0xFFFFFFFF : 0xB0C98AAE);
        }
    }

    private void drawPanel(DrawContext c, Panel p, int mx, int my, float a) {
        Feature f = p.f;
        layoutPanel(p);
        List<Row> rows = buildRows(f, p.w);
        int body = 0;
        for (Row r : rows) body += r.height;
        int view = p.bodyBottom() - p.bodyTop();
        float maxS = Math.max(0, body - view);
        p.scroll = Math.max(0, Math.min(maxS, p.scroll));

        float slide = (1f - a) * 24f;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(0f, slide);
        int my2 = (int) (my - slide);
        boolean top = !panels.isEmpty() && panels.get(panels.size() - 1) == p;

        Draw.shadow(c, p.x, p.y, p.w, p.h, 8);
        Draw.rounded(c, p.x, p.y, p.w, p.h, 8, alpha(top ? 0x55FFFFFF : WIN_BORDER, a));
        Draw.rounded(c, p.x + 1, p.y + 1, p.w - 2, p.h - 2, 7, alpha(WIN_BG, a));

        // заголовок: за него окно перетаскивается
        c.getMatrices().pushMatrix();
        c.getMatrices().translate((float) (p.x + 10), (float) (p.y + 7));
        c.getMatrices().scale(1.25f, 1.25f);
        text(c, fit(f.getName(), (int) ((p.w - 44) / 1.25f)), 0, 0, alpha(WHITE, a));
        c.getMatrices().popMatrix();
        int cx = p.x + p.w - 16, cy = p.y + 7;
        boolean hc = mx >= cx - 3 && mx < cx + 11 && my2 >= cy - 3 && my2 < cy + 12;
        text(c, "x", cx + 2, cy + 1, alpha(hc ? WHITE : 0xFFDDDDDD, a));
        c.fill(p.x + 1, p.y + 22, p.x + p.w - 1, p.y + 23, alpha(0x18FFFFFF, a));

        c.enableScissor(p.x + 1, p.bodyTop() + 1, p.x + p.w - 1, p.bodyBottom());
        int y = p.bodyTop() - (int) p.scroll + 3;
        int lx = p.x + 10, rx = p.x + p.w - 10, iw = p.w - 20;
        for (Row r : rows) {
            switch (r.type) {
                case Row.ENABLED -> {
                    text(c, "Включен", lx, y + 6, alpha(WHITE, a));
                    drawCheck(c, rx - 12, y + 3, f.isEnabled(), "w_en" + f.getId(), a);
                }
                case Row.BIND -> {
                    text(c, "Бинд", lx, y + 6, alpha(WHITE, a));
                    boolean waiting = listening == f;
                    String s = waiting ? "..." : keyName(f.getKey());
                    int bw = Math.max(40, textRenderer.getWidth(s) + 12);
                    Draw.rounded(c, rx - bw, y + 2, bw, 15, 4, alpha(waiting ? PICK_ON : 0x0CFFFFFF, a));
                    text(c, s, rx - bw + (bw - textRenderer.getWidth(s)) / 2, y + 6, alpha(waiting ? WHITE : 0xFFAAAAAA, a));
                }
                case Row.DESC -> {
                    int ly = y + 2;
                    for (OrderedText line : r.lines) {
                        c.drawTextWithShadow(textRenderer, line, lx, ly, alpha(0xFF9A9AAA, a));
                        ly += 10;
                    }
                }
                case Row.BOOL -> {
                    BooleanSetting b = (BooleanSetting) r.setting;
                    text(c, fit(b.getName(), iw - 24), lx, y + 6, alpha(WHITE, a));
                    drawCheck(c, rx - 12, y + 3, b.get(), "w_b" + f.getId() + b.getId(), a);
                }
                case Row.NUM -> {
                    NumberSetting n = (NumberSetting) r.setting;
                    String v = valueText(n);
                    int bw = textRenderer.getWidth(v) + 8;
                    text(c, fit(n.getName(), iw - bw - 6), lx, y + 2, alpha(WHITE, a));
                    Draw.rounded(c, rx - bw, y, bw, 12, 3, alpha(BADGE, a));
                    text(c, v, rx - bw + 4, y + 2, alpha(WHITE, a));
                    int ty = y + 20;
                    double frac = (n.get() - n.getMin()) / Math.max(1e-9, n.getMax() - n.getMin());
                    float sm = Anim.to("w_s" + f.getId() + n.getId(), (float) frac, 22f);
                    Draw.rounded(c, lx, ty - 1, iw, 3, 1, alpha(0x30FFFFFF, a));
                    Draw.rounded(c, lx, ty - 1, Math.max(2, (int) (iw * sm)), 3, 1, alpha(RANGE, a));
                    int tx = lx + (int) (iw * sm);
                    Draw.rounded(c, tx - 4, ty - 4, 8, 8, 4, alpha(n == dragging ? WHITE : 0xFFE9B6CF, a));
                }
                case Row.RESET -> {
                    boolean hv = mx >= lx && mx < rx && my2 >= y + 2 && my2 < y + 18;
                    Draw.rounded(c, lx, y + 2, iw, 16, 4, alpha(hv ? PICK_ON : 0x0CFFFFFF, a));
                    String s = "Сбросить настройки";
                    text(c, s, lx + (iw - textRenderer.getWidth(s)) / 2, y + 6, alpha(hv ? WHITE : 0xFFBBBBBB, a));
                }
                default -> {
                }
            }
            y += r.height;
        }
        c.disableScissor();
        if (maxS > 0) {
            int bh = Math.max(10, view * view / Math.max(1, body));
            int by = p.bodyTop() + (int) ((view - bh) * (p.scroll / maxS));
            c.fill(p.x + p.w - 4, by, p.x + p.w - 3, by + bh, alpha(0x50FFFFFF, a));
        }
        c.getMatrices().popMatrix();
    }

    private void drawCheck(DrawContext c, int x, int y, boolean on, String key, float a) {
        float t = Anim.to(key, on ? 1f : 0f, 16f);
        int col = lerp(0xFFFF3333, 0xFF3DDC84, t);
        Draw.rounded(c, x, y, 12, 12, 3, alpha(lerp(0x14FFFFFF, 0x2A3DDC84, t), a));
        col = alpha(col, a);
        if (t < 0.5f) {
            Draw.line(c, x + 3, y + 3, x + 8, y + 8, col);
            Draw.line(c, x + 8, y + 3, x + 3, y + 8, col);
            Draw.line(c, x + 4, y + 3, x + 9, y + 8, col);
            Draw.line(c, x + 9, y + 3, x + 4, y + 8, col);
        } else {
            Draw.line(c, x + 2, y + 6, x + 5, y + 9, col);
            Draw.line(c, x + 5, y + 9, x + 10, y + 3, col);
            Draw.line(c, x + 2, y + 7, x + 5, y + 10, col);
            Draw.line(c, x + 5, y + 10, x + 10, y + 4, col);
        }
    }

    // ---------- ввод ----------

    private int columnAt(double mx, double my) {
        if (my < colTop || my >= colBottom) return -1;
        for (int i = 0; i < COLS; i++) {
            if (mx >= colX(i) && mx < colX(i) + colW) return i;
        }
        return -1;
    }

    private void setSlider(NumberSetting n, double mx) {
        double t = (mx - dragX) / Math.max(1, dragW);
        n.set(n.getMin() + Math.max(0, Math.min(1, t)) * (n.getMax() - n.getMin()));
    }

    private void moveMenuBy(int dy) {
        ExtraData.menuX = mx0;
        ExtraData.menuY = clamp(my0 + dy, 0, height - mh);
        ExtraData.save();
    }

        public boolean mouseClicked(double mx, double my, int button) {
        if (closing) return true;
        pending = null;
        pendingRegion = -1;
        pendingPanel = null;
        moved = false;
        pressing = true;
        java.util.Arrays.fill(vel, 0f);
        for (Panel q : panels) q.vel = 0f;
        pressY = my;

        // окна настроек (сверху вниз по порядку)
        Panel p = panelAt(mx, my);
        if (p != null) {
            bringToFront(p);
            Feature f = p.f;
            int cx = p.x + p.w - 16;
            if (mx >= cx - 3 && mx < cx + 11 && my >= p.y + 4 && my < p.y + 21) {
                closePanel(p);
                return true;
            }
            if (my < p.y + PANEL_HEAD) {
                dragPanel = p;
                dragOffX = (int) mx - p.x;
                dragOffY = (int) my - p.y;
                return true;
            }
            if (my >= p.bodyTop() && my < p.bodyBottom()) {
                int y = p.bodyTop() - (int) p.scroll + 3;
                int lx = p.x + 10, iw = p.w - 20;
                for (Row r : buildRows(f, p.w)) {
                    if (my >= y && my < y + r.height) {
                        switch (r.type) {
                            case Row.ENABLED -> pending = f::toggle;
                            case Row.BIND -> pending = () -> listening = (listening == f ? null : f);
                            case Row.BOOL -> {
                                BooleanSetting b = (BooleanSetting) r.setting;
                                pending = b::toggle;
                            }
                            case Row.NUM -> {
                                NumberSetting n = (NumberSetting) r.setting;
                                if (my >= y + 12) {
                                    dragging = n;
                                    dragX = lx;
                                    dragW = iw;
                                    setSlider(n, mx);
                                    return true;
                                }
                            }
                            case Row.RESET -> pending = f::resetSettings;
                            default -> {
                            }
                        }
                        break;
                    }
                    y += r.height;
                }
            }
            pendingRegion = COLS;
            pendingPanel = p;
            return true;
        }

        if (!inMenu(mx, my)) {
            searchFocused = false;
            return false;
        }

        // ручка перемещения всей панели
        if (my < my0 + 12) {
            menuDrag = true;
            menuOffX = (int) mx - mx0;
            menuOffY = (int) my - my0;
            return true;
        }

        for (int i = 0; i < 2; i++) {
            int bx = btnX(i);
            if (mx >= bx && mx < bx + 17 && my >= searchY && my < searchY + 16) {
                moveMenuBy(i == 0 ? -24 : 24);
                return true;
            }
        }

        if (mx >= searchX() && mx < searchX() + searchW() && my >= searchY && my < searchY + 16) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        int col = columnAt(mx, my);
        if (col >= 0 && maxScroll(col) > 0 && mx >= colX(col) + colW - 14 && my >= itemsTop()) {
            barDrag = col;
            dragBar(col, my);
            return true;
        }
        if (col >= 0) {
            pendingRegion = col;
            List<Item> list = visible(col);
            int top = itemsTop();
            if (my >= top) {
                int n = (int) ((my - top + scroll[col]) / (ITEM_H + ITEM_GAP));
                int rem = (int) ((my - top + scroll[col]) % (ITEM_H + ITEM_GAP));
                if (n >= 0 && n < list.size() && rem < ITEM_H) {
                    Item it = list.get(n);
                    int ix = colX(col) + 4, iw = itemW(col);
                    if (it.link != null) {
                        pending = it.link;
                    } else {
                        Feature f = it.feature;
                        boolean onDots = mx >= ix + iw - 22;
                        if (button == 1) {
                            openPanel(f, true);
                            return true;
                        }
                        pending = onDots ? () -> openPanel(f, true) : f::toggle;
                    }
                }
            }
            return true;
        }
        return true;
    }

        public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) {
            setSlider(dragging, mx);
            return true;
        }
        if (dragPanel != null) {
            dragPanel.x = clamp((int) mx - dragOffX, 0, width - dragPanel.w);
            dragPanel.y = clamp((int) my - dragOffY, 0, height - dragPanel.h);
            return true;
        }
        if (menuDrag) {
            ExtraData.menuX = clamp((int) mx - menuOffX, 0, width - mw);
            ExtraData.menuY = clamp((int) my - menuOffY, 0, height - mh);
            return true;
        }
        if (barDrag >= 0) {
            dragBar(barDrag, my);
            return true;
        }
        if (pendingRegion >= 0) {
            if (!moved && Math.abs(my - pressY) > 3) moved = true;
            if (moved) {
                if (pendingRegion == COLS && pendingPanel != null) {
                    pendingPanel.scroll -= (float) dy;
                    pendingPanel.vel = (float) (-dy) * 0.9f + pendingPanel.vel * 0.1f;
                } else if (pendingRegion < COLS) {
                    scroll[pendingRegion] -= (float) dy;
                    vel[pendingRegion] = (float) (-dy) * 0.9f + vel[pendingRegion] * 0.1f;
                }
            }
            return true;
        }
        return false;
    }

        public boolean mouseReleased(double mx, double my, int button) {
        pressing = false;
        if (barDrag >= 0) {
            barDrag = -1;
            return true;
        }
        if (dragPanel != null) {
            ExtraData.PANELS.put(dragPanel.f.getId(), new int[]{dragPanel.x, dragPanel.y});
            dragPanel = null;
            saveLayout();
            return true;
        }
        if (menuDrag) {
            menuDrag = false;
            saveLayout();
            return true;
        }
        if (dragging != null) {
            dragging = null;
            Config.save();
            return true;
        }
        if (!moved) {
            java.util.Arrays.fill(vel, 0f);
            for (Panel q : panels) q.vel = 0f;
        }
        if (pending != null && !moved) {
            Runnable r = pending;
            pending = null;
            r.run();
            return true;
        }
        pending = null;
        pendingRegion = -1;
        pendingPanel = null;
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        Panel p = panelAt(mx, my);
        if (p != null) {
            p.scroll -= (float) (vAmount * 30);
            return true;
        }
        int col = columnAt(mx, my);
        if (col >= 0 && inMenu(mx, my)) {
            scroll[col] -= (float) (vAmount * 30);
            return true;
        }
        return super.mouseScrolled(mx, my, hAmount, vAmount);
    }

        public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && chr >= 32 && chr != 127 && search.length() < 30) {
            search += chr;
            for (int i = 0; i < COLS; i++) scroll[i] = 0;
            return true;
        }
        return false;
    }

        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || MoonBn.menuKey.matchesKey(new net.minecraft.client.input.KeyInput(keyCode, scanCode, modifiers))) {
                listening = null;
                return true;
            }
            listening.setKey(keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE ? -1 : keyCode);
            listening = null;
            Config.save();
            return true;
        }
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
            } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
                for (int i = 0; i < COLS; i++) scroll[i] = 0;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && !panels.isEmpty()) {
            for (int i = panels.size() - 1; i >= 0; i--) {
                if (!panels.get(i).closing) {
                    closePanel(panels.get(i));
                    return true;
                }
            }
        }
        if (MoonBn.menuKey.matchesKey(new net.minecraft.client.input.KeyInput(keyCode, scanCode, modifiers)) || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return false;
    }

    // --- 1.21.11 input API adapters ---
    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        return mouseClicked(click.x(), click.y(), click.button());
    }
    @Override
    public boolean mouseDragged(net.minecraft.client.gui.Click click, double dx, double dy) {
        return mouseDragged(click.x(), click.y(), click.button(), dx, dy);
    }
    @Override
    public boolean mouseReleased(net.minecraft.client.gui.Click click) {
        return mouseReleased(click.x(), click.y(), click.button());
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
