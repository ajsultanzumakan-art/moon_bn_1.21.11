package com.moonbn.gui;

import com.moonbn.MoonBn;
import com.moonbn.bind.BindManager;
import com.moonbn.bind.ItemBind;
import com.moonbn.bind.ItemPresets;
import com.moonbn.config.Config;
import com.moonbn.config.Presets;
import com.moonbn.config.Profiles;
import com.moonbn.friends.FriendManager;
import com.moonbn.module.impl.Follow;
import com.moonbn.module.Category;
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
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/** Меню moon_bn: боковая панель, карточки функций, окно настроек, режим перемещения HUD. */
public class MenuScreen extends Screen {
    private static final int SIDEBAR = 112;

    private static final int PANEL = 0xF0101016;
    private static final int PANEL_BORDER = 0xFF2A2A38;
    private static final int SIDEBAR_BG = 0xFF16161F;
    private static final int POPUP_BG = 0xFF15151E;
    private static final int CARD = 0xFF1C1C28;
    private static final int CARD_HOVER = 0xFF252536;
    private static final int FIELD = 0xFF0E0E16;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFF9096A8;
    private static final int RED = 0xFFFF5566;
    private static final int MAX_BINDS = 20;

    private enum Tab {
        COMBAT("Бой", Category.COMBAT),
        MOVEMENT("Движение", Category.MOVEMENT),
        VISUAL("Визуал", Category.VISUAL),
        COMBAT_HUD("Combat HUD", Category.COMBAT_HUD),
        PVE("ПвЕ", Category.PVE),
        HW("ХВ Хелпер", Category.HW),
        OPT("Оптимизация", Category.OPT),
        SEARCH("Поиск", null),
        FAVS("Избранное", null),
        BINDS("Бинды", null),
        FRIENDS("Друзья", null),
        PLAYERS("Игроки", null),
        PROFILES("Профили", null),
        MORE("Системы", null),
        HUD("Перемещение", null);

        final String title;
        final Category category;

        Tab(String title, Category category) {
            this.title = title;
            this.category = category;
        }
    }

    /** Положение окна запоминается между открытиями меню. */
    private static int panelDX, panelDY;

    private int pw, ph, px, py;
    private long openedAt = System.currentTimeMillis();
    private int barDrag; // 0 нет, 1 основная полоса, 2 полоса окна настроек
    private String codeText = "";
    private boolean codeFocused;
    private String searchText = "";
    private boolean searchFocused;
    private String codeStatus = "";
    private long codeStatusAt;
    private Tab tab = Tab.COMBAT;
    private double scroll;
    private double popupScroll;
    private Feature popup;
    /** Что сейчас ждёт нажатия клавиши: Feature или ItemBind. */
    private Object listening;

    private NumberSetting dragging;
    private int dragX, dragW;

    private boolean draggingPanel;
    private Feature draggingHud;
    private double dragAccX, dragAccY;

    public MenuScreen() {
        super(Text.literal("moon_bn"));
    }

    /** Открывает меню сразу на нужной вкладке (BINDS, FRIENDS, PLAYERS, PROFILES, MORE, HUD). */
    public MenuScreen(String tabName) {
        this();
        try {
            tab = Tab.valueOf(tabName);
        } catch (IllegalArgumentException ignored) {
            // неизвестное имя вкладки: остаётся первая
        }
    }

    /** Открыто ли сейчас меню (HUD-панели в этот момент показывают образец). */
    public static boolean isOpen() {
        return MinecraftClient.getInstance().currentScreen instanceof MenuScreen
                || MinecraftClient.getInstance().currentScreen instanceof GridMenuScreen;
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        pw = Math.min(520, width - 16);
        ph = Math.min(320, height - 16);
        px = clampInt((width - pw) / 2 + panelDX, 0, Math.max(0, width - pw));
        py = clampInt((height - ph) / 2 + panelDY, 0, Math.max(0, height - ph));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Config.save();
    }

    /** Фон рисуем сами в render(), чтобы не включалось размытие. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    // ---------- помощники ----------

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void centered(DrawContext c, String s, int x, int y, int w, int color) {
        c.drawTextWithShadow(textRenderer, s, x + (w - textRenderer.getWidth(s)) / 2, y, color);
    }

    private static String keyName(int key) {
        if (key < 0) return "Нет";
        String s = InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
        return s.length() > 9 ? s.substring(0, 9) : s;
    }

    // ---------- геометрия ----------

    private int contentLeft() { return px + SIDEBAR + 12; }
    private int contentTop() { return py + 44; }
    private int contentBottom() { return py + ph - 26; }
    private int contentWidth() { return pw - SIDEBAR - 12 - 16; }

    private int popupWidth() { return Math.min(280, pw - 40); }
    private int popupInnerWidth() { return popupWidth() - 20; }

    private int[] popupBounds(List<Row> rows) {
        int ww = popupWidth();
        int wh = Math.min(ph - 24, totalHeight(rows) + 40);
        return new int[]{px + (pw - ww) / 2, py + (ph - wh) / 2, ww, wh};
    }

    /** Шаг между вкладками сжимается на низких экранах, чтобы все девять помещались. */
    private int tabStep() {
        return Math.max(15, Math.min(20, (ph - 56) / Tab.values().length));
    }

    private Tab tabAt(int mx, int my) {
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            if (in(mx, my, px + 12, py + 46 + i * tabStep(), SIDEBAR - 18, Math.min(19, tabStep()))) return tabs[i];
        }
        return null;
    }

    private int doneX() { return (width - 110) / 2; }
    private int doneY() { return height - 40; }

    // ---------- строки ----------

    private abstract class Row {
        abstract int height();

        abstract void draw(DrawContext c, int x, int y, int w, int mx, int my);

        boolean click(int x, int y, int w, int mx, int my, int button) {
            return false;
        }
    }

    private class Gap extends Row {
        private final int h;

        Gap(int h) {
            this.h = h;
        }

        @Override
        int height() {
            return h;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
        }
    }

    private class Desc extends Row {
        private final List<OrderedText> lines;

        Desc(String text, int width) {
            lines = textRenderer.wrapLines(Text.literal(text), width - 16);
        }

        @Override
        int height() {
            return lines.size() * 10 + 4;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            int ly = y + 2;
            for (OrderedText line : lines) {
                c.drawTextWithShadow(textRenderer, line, x + 8, ly, TEXT_DIM);
                ly += 10;
            }
        }
    }

    /** Ряд из двух карточек функций. */
    private class CardRow extends Row {
        private final Feature a;
        private final Feature b;

        CardRow(Feature a, Feature b) {
            this.a = a;
            this.b = b;
        }

        @Override
        int height() {
            return 44;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            int cw = (w - 8) / 2;
            drawCard(c, a, x, y, cw, mx, my);
            if (b != null) drawCard(c, b, x + cw + 8, y, cw, mx, my);
        }

        private void drawCard(DrawContext c, Feature f, int x, int y, int cw, int mx, int my) {
            boolean hover = in(mx, my, x, y, cw, 38);
            float h = Anim.to("card:" + f.getId(), hover ? 1.0f : 0.0f, 16.0f);
            float on = Anim.to("cardon:" + f.getId(), f.isEnabled() ? 1.0f : 0.0f, 12.0f);

            int bg = Draw.mix(Draw.mix(CARD, CARD_HOVER, h), Draw.ACCENT, 0.10f * on);
            Draw.rounded(c, x, y, cw, 38, 6, Draw.mix(0xFF262636, Draw.ACCENT, 0.55f * on + 0.20f * h));
            Draw.rounded(c, x + 1, y + 1, cw - 2, 36, 5, bg);
            if (on > 0.02f) Draw.rounded(c, x + 1, y + 9, 2, 20, 1, Draw.mix(bg, Draw.ACCENT, on));

            c.drawTextWithShadow(textRenderer, f.getName(), x + 10, y + 8, TEXT);
            String desc = textRenderer.trimToWidth(f.getDescription(), cw - 44);
            c.drawTextWithShadow(textRenderer, desc, x + 10, y + 22, TEXT_DIM);

            Draw.toggle(c, x + cw - 32, y + 9, on);
            boolean fav = com.moonbn.config.ExtraData.isFavorite(f.getId());
            boolean starHover = in(mx, my, x + cw - 52, y + 8, 16, 14);
            c.drawTextWithShadow(textRenderer, fav ? "\u2605" : "\u2606", x + cw - 48, y + 10,
                    fav ? 0xFFFFD84D : (starHover ? TEXT : TEXT_DIM));

            boolean gearHover = in(mx, my, x + cw - 28, y + 22, 22, 14);
            c.drawTextWithShadow(textRenderer, "...", x + cw - 22, y + 24,
                    gearHover ? Draw.ACCENT_TEXT : TEXT_DIM);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            int cw = (w - 8) / 2;
            Feature f;
            int fx;
            if (mx < x + cw) {
                f = a;
                fx = x;
            } else if (mx >= x + cw + 8) {
                f = b;
                fx = x + cw + 8;
            } else {
                return false;
            }
            if (f == null || my >= y + 38) return false;

            if (in(mx, my, fx + cw - 52, y + 8, 16, 14)) {
                com.moonbn.config.ExtraData.toggleFavorite(f.getId());
                return true;
            }
            if (button == 1 || in(mx, my, fx + cw - 28, y + 22, 22, 14)) {
                popup = f;
                popupScroll = 0;
                return true;
            }
            f.toggle();
            Config.save();
            return true;
        }
    }

    private class SwitchRow extends Row {
        private final String label;
        private final BooleanSupplier value;
        private final Runnable toggle;

        SwitchRow(String label, BooleanSupplier value, Runnable toggle) {
            this.label = label;
            this.value = value;
            this.toggle = toggle;
        }

        @Override
        int height() {
            return 22;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            if (in(mx, my, x, y, w, 22)) Draw.rounded(c, x, y, w, 22, 5, CARD_HOVER);
            c.drawTextWithShadow(textRenderer, label, x + 8, y + 7, TEXT);
            float t = Anim.to("sw:" + (popup != null ? popup.getId() : "") + label, value.getAsBoolean() ? 1.0f : 0.0f, 14.0f);
            Draw.toggle(c, x + w - 30, y + 5, t);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            toggle.run();
            Config.save();
            return true;
        }
    }

    private class BindRow extends Row {
        private final Feature feature;

        BindRow(Feature feature) {
            this.feature = feature;
        }

        @Override
        int height() {
            return 24;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            c.drawTextWithShadow(textRenderer, "Клавиша", x + 8, y + 8, TEXT);
            int bx = x + w - 80;
            Draw.rounded(c, bx, y + 4, 72, 16, 4, FIELD);
            boolean waiting = listening == feature;
            centered(c, waiting ? "..." : keyName(feature.getKey()), bx, y + 8, 72,
                    waiting ? Draw.ACCENT_TEXT : TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            listening = feature;
            return true;
        }
    }

    private class SliderRow extends Row {
        private final NumberSetting setting;

        SliderRow(NumberSetting setting) {
            this.setting = setting;
        }

        @Override
        int height() {
            return 30;
        }

        private String format() {
            return setting.isInteger()
                    ? String.valueOf(setting.getInt())
                    : String.format(Locale.ROOT, "%.1f", setting.get());
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            c.drawTextWithShadow(textRenderer, setting.getName(), x + 8, y + 4, TEXT);
            String value = format();
            c.drawTextWithShadow(textRenderer, value, x + w - 8 - textRenderer.getWidth(value), y + 4, Draw.ACCENT_TEXT);

            int tx = x + 8;
            int tw = w - 16;
            double fraction = (setting.get() - setting.getMin()) / (setting.getMax() - setting.getMin());
            int filled = (int) (tw * Math.max(0, Math.min(1, fraction)));

            Draw.rounded(c, tx, y + 18, tw, 6, 3, FIELD);
            if (filled > 0) Draw.rounded(c, tx, y + 18, Math.max(6, filled), 6, 3, Draw.ACCENT);
            int knobX = clampInt(tx + filled - 4, tx, tx + tw - 8);
            Draw.rounded(c, knobX - 1, y + 16, 10, 10, 5, Draw.mix(Draw.ACCENT, 0xFF000000, 0.5f));
            Draw.rounded(c, knobX, y + 17, 8, 8, 4, TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            dragging = setting;
            dragX = x + 8;
            dragW = w - 16;
            applySlider(mx);
            return true;
        }
    }

    private class ItemBindRow extends Row {
        private final ItemBind bind;

        ItemBindRow(ItemBind bind) {
            this.bind = bind;
        }

        @Override
        int height() {
            return 32;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 28, 6, in(mx, my, x, y, w - 112, 28) ? CARD_HOVER : CARD);
            c.drawTextWithShadow(textRenderer, "Предмет: " + ItemPresets.nameOf(bind.item), x + 10, y + 10, TEXT);

            int kx = x + w - 108;
            Draw.rounded(c, kx, y + 6, 72, 16, 4, FIELD);
            boolean waiting = listening == bind;
            centered(c, waiting ? "..." : keyName(bind.key), kx, y + 10, 72, waiting ? Draw.ACCENT_TEXT : TEXT);

            int dx = x + w - 30;
            boolean delHover = in(mx, my, dx, y + 6, 22, 16);
            Draw.rounded(c, dx, y + 6, 22, 16, 4, delHover ? 0xFF6A2A36 : FIELD);
            centered(c, "X", dx, y + 10, 22, RED);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            if (my >= y + 28) return false;
            if (mx >= x + w - 30) {
                BindManager.ITEM_BINDS.remove(bind);
                Config.save();
                return true;
            }
            if (mx >= x + w - 108) {
                listening = bind;
                return true;
            }
            bind.item = ItemPresets.cycle(bind.item, button == 1 ? -1 : 1);
            Config.save();
            return true;
        }
    }

    private class AddRow extends Row {
        @Override
        int height() {
            return 26;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 24, 6, in(mx, my, x, y, w, 24) ? Draw.ACCENT_HOVER : Draw.ACCENT);
            centered(c, "+ Добавить бинд", x, y + 8, w, TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            if (BindManager.ITEM_BINDS.size() < MAX_BINDS) {
                BindManager.ITEM_BINDS.add(new ItemBind(-1, ItemPresets.DEFAULT));
                Config.save();
            }
            return true;
        }
    }

    private class ProfileRow extends Row {
        private final int slot;

        ProfileRow(int slot) {
            this.slot = slot;
        }

        @Override
        int height() {
            return 28;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 24, 6, CARD);
            boolean filled = Profiles.has(slot);
            c.drawTextWithShadow(textRenderer, "Профиль " + slot, x + 10, y + 4, TEXT);
            c.drawTextWithShadow(textRenderer, filled ? "сохранён" : "пусто", x + 10, y + 14, TEXT_DIM);

            int bw = 62;
            int loadX = x + w - bw - 6;
            int saveX = loadX - bw - 4;
            boolean saveHover = in(mx, my, saveX, y + 4, bw, 16);
            boolean loadHover = in(mx, my, loadX, y + 4, bw, 16);
            Draw.rounded(c, saveX, y + 4, bw, 16, 4, saveHover ? Draw.ACCENT_HOVER : Draw.ACCENT);
            centered(c, "Сохранить", saveX, y + 8, bw, TEXT);
            Draw.rounded(c, loadX, y + 4, bw, 16, 4, loadHover ? CARD_HOVER : FIELD);
            centered(c, "Загрузить", loadX, y + 8, bw, filled ? TEXT : TEXT_DIM);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            if (my >= y + 24) return false;
            int bw = 62;
            int loadX = x + w - bw - 6;
            int saveX = loadX - bw - 4;
            if (mx >= saveX && mx < saveX + bw) {
                Profiles.save(slot);
                return true;
            }
            if (mx >= loadX && mx < loadX + bw) {
                Profiles.load(slot);
                return true;
            }
            return false;
        }
    }

    /** Состояние преследования и кнопка включения. */
    private class FollowControlRow extends Row {
        @Override
        int height() {
            return 34;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            boolean on = Follow.isFollowing();
            Draw.rounded(c, x, y, w, 30, 6, CARD);
            String target = Follow.target().isEmpty() ? "не выбрана" : Follow.target();
            c.drawTextWithShadow(textRenderer, "Цель: " + target, x + 10, y + 5, TEXT);
            c.drawTextWithShadow(textRenderer, on ? "Преследование: включено" : "Преследование: выключено",
                    x + 10, y + 18, on ? 0xFF55FF77 : TEXT_DIM);

            int bw = 96;
            int bx = x + w - bw - 6;
            boolean hover = in(mx, my, bx, y + 7, bw, 16);
            int base = on ? 0xFF6A2A36 : Draw.ACCENT;
            int hov = on ? 0xFF8A2A3A : Draw.ACCENT_HOVER;
            Draw.rounded(c, bx, y + 7, bw, 16, 4, hover ? hov : base);
            centered(c, on ? "Остановить" : "Преследовать", bx, y + 11, bw, TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            int bw = 96;
            int bx = x + w - bw - 6;
            if (mx >= bx && mx < bx + bw && my < y + 30) {
                Follow.toggleFollowing();
                return true;
            }
            return false;
        }
    }

    private class PlayerRow extends Row {
        private final String name;

        PlayerRow(String name) {
            this.name = name;
        }

        @Override
        int height() {
            return 26;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            boolean selected = name.equalsIgnoreCase(Follow.target());
            boolean hover = in(mx, my, x, y, w, 22);
            int bg = selected ? Draw.mix(CARD, Draw.ACCENT, 0.25f) : (hover ? CARD_HOVER : CARD);
            Draw.rounded(c, x, y, w, 22, 6, bg);
            if (selected) Draw.rounded(c, x + 1, y + 5, 2, 12, 1, Draw.ACCENT_TEXT);

            boolean friend = FriendManager.isFriend(name);
            if (friend) Draw.rounded(c, x + 10, y + 8, 5, 5, 2, 0xFF55FF77);
            c.drawTextWithShadow(textRenderer, name, x + (friend ? 20 : 10), y + 7, TEXT);
            if (selected) {
                String tag = "цель";
                c.drawTextWithShadow(textRenderer, tag, x + w - 10 - textRenderer.getWidth(tag), y + 7, Draw.ACCENT_TEXT);
            }
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            if (my >= y + 22) return false;
            Follow.setTarget(name);
            return true;
        }
    }

    private class CodeRow extends Row {
        @Override
        int height() {
            return 46;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 42, 6, CARD);
            c.drawTextWithShadow(textRenderer, "Код конфига (8 символов)", x + 10, y + 6, TEXT);

            boolean fresh = System.currentTimeMillis() - codeStatusAt < 4000;
            if (fresh && !codeStatus.isEmpty()) {
                int color = codeStatus.startsWith("OK") ? 0xFF55FF77 : RED;
                c.drawTextWithShadow(textRenderer, codeStatus, x + w - 10 - textRenderer.getWidth(codeStatus), y + 6, color);
            }

            int fieldW = w - 100;
            Draw.rounded(c, x + 10, y + 20, fieldW, 16, 4, codeFocused ? Draw.ACCENT : PANEL_BORDER);
            Draw.rounded(c, x + 11, y + 21, fieldW - 2, 14, 3, FIELD);
            boolean caret = codeFocused && (System.currentTimeMillis() / 500) % 2 == 0;
            String shown = codeText.isEmpty() && !codeFocused ? "нажми и введи код" : codeText + (caret ? "_" : "");
            c.drawTextWithShadow(textRenderer, shown, x + 16, y + 24, codeText.isEmpty() ? TEXT_DIM : TEXT);

            int bx = x + w - 82;
            boolean hover = in(mx, my, bx, y + 20, 72, 16);
            Draw.rounded(c, bx, y + 20, 72, 16, 4, hover ? CARD_HOVER : FIELD);
            centered(c, "Вставить", bx, y + 24, 72, TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            int bx = x + w - 82;
            if (in(mx, my, bx, y + 20, 72, 16)) {
                pasteCode();
                return true;
            }
            if (in(mx, my, x + 10, y + 20, w - 100, 16)) {
                codeFocused = true;
                return true;
            }
            return false;
        }
    }

    private class SearchRow extends Row {
        @Override
        int height() {
            return 26;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 22, 6, searchFocused ? Draw.ACCENT : PANEL_BORDER);
            Draw.rounded(c, x + 1, y + 1, w - 2, 20, 5, FIELD);
            boolean caret = searchFocused && (System.currentTimeMillis() / 500) % 2 == 0;
            String shown = searchText.isEmpty() && !searchFocused ? "поиск по названию и описанию" : searchText + (caret ? "_" : "");
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(shown, w - 16), x + 8, y + 7,
                    searchText.isEmpty() ? TEXT_DIM : TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            searchFocused = true;
            return true;
        }
    }

    private class LinkRow extends Row {
        private final String title;
        private final String desc;
        private final Runnable action;

        LinkRow(String title, String desc, Runnable action) {
            this.title = title;
            this.desc = desc;
            this.action = action;
        }

        @Override
        int height() {
            return 38;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            boolean hover = in(mx, my, x, y, w, 34);
            Draw.rounded(c, x, y, w, 34, 6, hover ? CARD_HOVER : CARD);
            Draw.rounded(c, x + 1, y + 8, 2, 18, 1, Draw.ACCENT);
            c.drawTextWithShadow(textRenderer, title, x + 10, y + 6, TEXT);
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(desc, w - 40), x + 10, y + 19, TEXT_DIM);
            c.drawTextWithShadow(textRenderer, ">", x + w - 14, y + 13, hover ? Draw.ACCENT_TEXT : TEXT_DIM);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            if (my >= y + 34) return false;
            Config.save();
            action.run();
            return true;
        }
    }

    private class PresetRow extends Row {
        private final Presets.Preset preset;

        PresetRow(Presets.Preset preset) {
            this.preset = preset;
        }

        @Override
        int height() {
            return 34;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 30, 6, CARD);
            c.drawTextWithShadow(textRenderer, preset.title(), x + 10, y + 5, TEXT);
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(preset.description(), w - 100),
                    x + 10, y + 18, TEXT_DIM);

            int bw = 70;
            int bx = x + w - bw - 6;
            boolean hover = in(mx, my, bx, y + 7, bw, 16);
            Draw.rounded(c, bx, y + 7, bw, 16, 4, hover ? Draw.ACCENT_HOVER : Draw.ACCENT);
            centered(c, "Применить", bx, y + 11, bw, TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            int bw = 70;
            int bx = x + w - bw - 6;
            if (mx >= bx && mx < bx + bw && my < y + 30) {
                popup = null;
                listening = null;
                Presets.apply(preset.id(), true);
                return true;
            }
            return false;
        }
    }

    private class ResetRow extends Row {
        @Override
        int height() {
            return 26;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 24, 6, in(mx, my, x, y, w, 24) ? 0xFF8A2A3A : 0xFF6A2A36);
            centered(c, "Сбросить все настройки", x, y + 8, w, TEXT);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            popup = null;
            listening = null;
            Profiles.resetAll();
            return true;
        }
    }

    private class FriendRow extends Row {
        private final String name;

        FriendRow(String name) {
            this.name = name;
        }

        @Override
        int height() {
            return 28;
        }

        @Override
        void draw(DrawContext c, int x, int y, int w, int mx, int my) {
            Draw.rounded(c, x, y, w, 24, 6, CARD);
            c.drawTextWithShadow(textRenderer, name, x + 10, y + 8, TEXT);

            int dx = x + w - 30;
            boolean delHover = in(mx, my, dx, y + 4, 22, 16);
            Draw.rounded(c, dx, y + 4, 22, 16, 4, delHover ? 0xFF6A2A36 : FIELD);
            centered(c, "X", dx, y + 8, 22, RED);
        }

        @Override
        boolean click(int x, int y, int w, int mx, int my, int button) {
            if (mx >= x + w - 30 && my < y + 24) {
                FriendManager.remove(name);
                Config.save();
                return true;
            }
            return false;
        }
    }

        public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && tab == Tab.SEARCH) {
            if (chr >= 32 && chr != 127 && searchText.length() < 40) {
                searchText += chr;
                scroll = 0;
            }
            return true;
        }
        if (codeFocused && tab == Tab.PROFILES) {
            if (Character.isLetterOrDigit(chr) && chr < 128 && codeText.length() < 8) {
                codeText += Character.toUpperCase(chr);
                if (codeText.length() == 8) submitCode();
            }
            return true;
        }
        return false;
    }

    private void pasteCode() {
        String clip = MinecraftClient.getInstance().keyboard.getClipboard();
        if (clip == null) return;
        StringBuilder sb = new StringBuilder();
        for (char ch : clip.toCharArray()) {
            if (Character.isLetterOrDigit(ch) && ch < 128 && sb.length() < 8) sb.append(Character.toUpperCase(ch));
        }
        codeText = sb.toString();
        if (codeText.length() == 8) submitCode();
    }

    private void submitCode() {
        String title = Presets.applyCode(codeText);
        codeStatusAt = System.currentTimeMillis();
        if (title != null) {
            codeStatus = "OK: " + title;
            codeText = "";
            codeFocused = false;
        } else {
            codeStatus = "Неверный код";
        }
    }

    // ---------- списки строк ----------

    private List<Row> buildRows() {
        List<Row> rows = new ArrayList<>();

        if (tab == Tab.SEARCH) {
            rows.add(new SearchRow());
            rows.add(new Gap(4));
            String q = searchText.trim().toLowerCase(java.util.Locale.ROOT);
            List<Feature> found = new ArrayList<>();
            for (Feature f : FeatureManager.all()) {
                if (q.isEmpty() || f.getName().toLowerCase(java.util.Locale.ROOT).contains(q)
                        || f.getId().contains(q) || f.getDescription().toLowerCase(java.util.Locale.ROOT).contains(q)
                        || f.getSettings().stream().anyMatch(s -> s.getName().toLowerCase(java.util.Locale.ROOT).contains(q))) {
                    found.add(f);
                }
            }
            if (found.isEmpty()) rows.add(new Desc("Ничего не найдено.", contentWidth()));
            for (int i = 0; i < found.size(); i += 2) {
                rows.add(new CardRow(found.get(i), i + 1 < found.size() ? found.get(i + 1) : null));
            }
            return rows;
        }

        if (tab == Tab.FAVS) {
            rows.add(new Desc("Избранные функции. Звёздочка на карточке добавляет и убирает функцию из этого списка.", contentWidth()));
            rows.add(new Gap(4));
            List<Feature> favs = new ArrayList<>();
            for (Feature f : FeatureManager.all()) if (com.moonbn.config.ExtraData.isFavorite(f.getId())) favs.add(f);
            if (favs.isEmpty()) rows.add(new Desc("Пока пусто.", contentWidth()));
            for (int i = 0; i < favs.size(); i += 2) {
                rows.add(new CardRow(favs.get(i), i + 1 < favs.size() ? favs.get(i + 1) : null));
            }
            return rows;
        }

        if (tab == Tab.MORE) {
            rows.add(new Desc("Отдельные окна. Все они работают и в главном меню, без входа в мир.", contentWidth()));
            rows.add(new Gap(4));
            rows.add(new LinkRow("Аккаунты", "Список аккаунтов и переключение без перезапуска игры",
                    () -> client.setScreen(new AccountScreen(this))));
            rows.add(new LinkRow("Быстрые настройки", "Избранные функции и быстрый поиск одним списком",
                    () -> client.setScreen(new QuickScreen(this))));
            rows.add(new LinkRow("Макросы", "Клавиша запускает набор действий",
                    () -> client.setScreen(new ScriptScreen(this, ScriptScreen.Kind.MACROS))));
            rows.add(new LinkRow("Свои команды", "Свои команды и алиасы: .имя в чате",
                    () -> client.setScreen(new ScriptScreen(this, ScriptScreen.Kind.COMMANDS))));
            rows.add(new LinkRow("История серверов", "Серверы, на которых ты был, и быстрое подключение",
                    () -> client.setScreen(new ServerScreen(this))));
            rows.add(new LinkRow("Сессии", "Время игры и история сессий",
                    () -> client.setScreen(new SessionScreen(this))));
            rows.add(new LinkRow("Moon Cloud", "Синхронизация настроек через папку (Syncthing, Dropbox)",
                    () -> client.setScreen(new CloudScreen(this))));
            rows.add(new LinkRow("Moon Store", "Каталог тем, скриптов и профилей",
                    () -> client.setScreen(new StoreScreen(this))));
            rows.add(new LinkRow("Скрипты", "Включение, создание, правка и ошибки скриптов",
                    () -> client.setScreen(new ScriptScreen(this))));
            rows.add(new LinkRow("Конфиги 3.0", "Библиотека конфигов, профили, серверы, предпросмотр",
                    () -> client.setScreen(new ConfigScreen(this))));
            rows.add(new LinkRow("Автопокупка 2.0", "Списки покупок, фильтры, редактор предметов",
                    () -> client.setScreen(new BuyScreen(this))));
            return rows;
        }

        if (tab == Tab.BINDS) {
            rows.add(new Desc("Назначь клавишу: при нажатии используется предмет из хотбара или второй руки. "
                    + "Клик по названию предмета меняет предмет (ПКМ - назад), клик по полю клавиши назначает её, X удаляет бинд.",
                    contentWidth()));
            rows.add(new Gap(4));
            for (ItemBind bind : BindManager.ITEM_BINDS) {
                rows.add(new ItemBindRow(bind));
            }
            rows.add(new Gap(2));
            rows.add(new AddRow());
            return rows;
        }

        if (tab == Tab.FRIENDS) {
            rows.add(new Desc("Друзья не попадают под КиллАуру. Добавить: команда /moonfriend add ник в чате или клавиша функции «Друзья» (наведи прицел на игрока и нажми). Удалить: X.", contentWidth()));
            rows.add(new Gap(4));
            List<String> names = FriendManager.all();
            if (names.isEmpty()) rows.add(new Desc("Список пока пуст.", contentWidth()));
            for (String friend : names) rows.add(new FriendRow(friend));
            return rows;
        }

        if (tab == Tab.PLAYERS) {
            rows.add(new Desc("Игроки на сервере. Нажми на игрока, чтобы выбрать цель, затем «Преследовать». "
                    + "Игрок должен быть в зоне прорисовки. Идёт по прямой, прыгает через препятствия.", contentWidth()));
            rows.add(new Gap(4));
            rows.add(new FollowControlRow());
            rows.add(new Gap(4));
            MinecraftClient mcc = MinecraftClient.getInstance();
            List<String> names = new ArrayList<>();
            if (mcc.getNetworkHandler() != null && mcc.player != null) {
                String self = mcc.player.getName().getString();
                for (net.minecraft.client.network.PlayerListEntry entry : mcc.getNetworkHandler().getPlayerList()) {
                    String name = entry.getProfile().name();
                    if (!name.equalsIgnoreCase(self)) names.add(name);
                }
            }
            java.util.Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
            if (names.isEmpty()) rows.add(new Desc("Других игроков нет.", contentWidth()));
            for (String name : names) rows.add(new PlayerRow(name));
            return rows;
        }

        if (tab == Tab.PROFILES) {
            rows.add(new Desc("Профили хранят все настройки и клавиши функций. Например, один для ХвХ, другой для анархии. "
                    + "Сохранить записывает текущие настройки, Загрузить применяет их.", contentWidth()));
            rows.add(new Gap(4));
            rows.add(new CodeRow());
            rows.add(new Gap(6));
            rows.add(new Desc("Готовые конфиги (клавиши и бинды предметов сохраняются):", contentWidth()));
            for (Presets.Preset preset : Presets.ALL) rows.add(new PresetRow(preset));
            rows.add(new Gap(6));
            rows.add(new Desc("Твои профили:", contentWidth()));
            for (int slot = 1; slot <= Profiles.COUNT; slot++) rows.add(new ProfileRow(slot));
            rows.add(new Gap(6));
            rows.add(new ResetRow());
            return rows;
        }

        if (tab.category == null) return rows;
        List<Feature> features = FeatureManager.byCategory(tab.category);
        for (int i = 0; i < features.size(); i += 2) {
            rows.add(new CardRow(features.get(i), i + 1 < features.size() ? features.get(i + 1) : null));
        }
        return rows;
    }

    private List<Row> buildPopupRows(Feature f) {
        List<Row> rows = new ArrayList<>();
        rows.add(new SwitchRow("Включен", f::isEnabled, f::toggle));
        rows.add(new BindRow(f));
        rows.add(new Gap(2));
        rows.add(new Desc(f.getDescription(), popupInnerWidth()));
        rows.add(new Gap(4));
        for (Setting s : f.getSettings()) {
            if (s instanceof BooleanSetting b) rows.add(new SwitchRow(b.getName(), b::get, b::toggle));
            else if (s instanceof NumberSetting n) rows.add(new SliderRow(n));
        }
        return rows;
    }

    private int totalHeight(List<Row> rows) {
        int total = 0;
        for (Row r : rows) total += r.height();
        return total;
    }

    private void clampScroll(List<Row> rows) {
        int view = contentBottom() - contentTop();
        scroll = Math.max(0, Math.min(Math.max(0, totalHeight(rows) - view), scroll));
    }

    private void clampPopupScroll(List<Row> rows, int[] bounds) {
        int view = bounds[3] - 38;
        popupScroll = Math.max(0, Math.min(Math.max(0, totalHeight(rows) - view), popupScroll));
    }

    private void applySlider(int mouseX) {
        if (dragging == null || dragW <= 0) return;
        double fraction = Math.max(0, Math.min(1, (mouseX - dragX) / (double) dragW));
        dragging.set(dragging.getMin() + fraction * (dragging.getMax() - dragging.getMin()));
    }

    // ---------- отрисовка ----------

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        Anim.frame();
        if (tab == Tab.HUD) {
            renderHudEditor(c, mx, my);
            return;
        }

        // Поднимаем меню по глубине выше HUD и всего, что нарисовано до него (иначе их текст пробивается сквозь плашки)
        float open = Math.min(1.0f, (System.currentTimeMillis() - openedAt) / 220.0f);
        open = 1.0f - (1.0f - open) * (1.0f - open) * (1.0f - open);
        float scale = 0.95f + 0.05f * open;
        float centerX = px + pw / 2.0f;
        float centerY = py + ph / 2.0f;

        c.getMatrices().pushMatrix();
        c.getMatrices().translate(0.0f, 0.0f);
        c.getMatrices().translate(centerX, centerY);
        c.getMatrices().scale(scale, scale);
        c.getMatrices().translate(-centerX, -centerY);

        c.fill(0, 0, width, height, ((int) (0xA0 * open)) << 24);
        Draw.shadow(c, px, py, pw, ph, 10);
        Draw.rounded(c, px, py, pw, ph, 10, Draw.mix(PANEL_BORDER, Draw.ACCENT, 0.25f));
        Draw.rounded(c, px + 1, py + 1, pw - 2, ph - 2, 9, PANEL);
        Draw.rounded(c, px + 12, py + 1, pw - 24, 2, 1, Draw.ACCENT);

        // боковая панель
        Draw.rounded(c, px + 6, py + 6, SIDEBAR - 6, ph - 12, 7, SIDEBAR_BG);
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(1.25f, 1.25f);
        c.drawTextWithShadow(textRenderer, "moon_bn", (int) ((px + 16) / 1.25f), (int) ((py + 14) / 1.25f), Draw.ACCENT_TEXT);
        c.getMatrices().popMatrix();
        c.drawTextWithShadow(textRenderer, "v1.0.0", px + 16, py + 29, TEXT_DIM);

        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 12;
            int ty = py + 46 + i * tabStep();
            int tw = SIDEBAR - 18;
            boolean selected = tabs[i] == tab;
            boolean hover = in(mx, my, tx, ty, tw, 20);
            float glow = Anim.to("tab:" + tabs[i].title, selected ? 1.0f : (hover ? 0.55f : 0.0f), 14.0f);
            if (glow > 0.01f) {
                int bg = selected ? Draw.mix(SIDEBAR_BG, Draw.ACCENT, 0.35f) : Draw.mix(SIDEBAR_BG, CARD_HOVER, glow);
                Draw.rounded(c, tx, ty, tw, 20, 6, bg);
            }
            if (selected) Draw.rounded(c, tx + 2, ty + 5, 3, 10, 1, Draw.ACCENT_TEXT);
            c.drawTextWithShadow(textRenderer, tabs[i].title, tx + 10 + (selected ? 2 : 0), ty + 6,
                    Draw.mix(TEXT_DIM, TEXT, glow));
        }

        // заголовок вкладки (крупнее)
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(1.4f, 1.4f);
        c.drawTextWithShadow(textRenderer, tab.title, (int) (contentLeft() / 1.4f), (int) ((py + 14) / 1.4f), TEXT);
        c.getMatrices().popMatrix();
        Draw.rounded(c, contentLeft(), py + 33, 26, 2, 1, Draw.ACCENT);

        // содержимое
        List<Row> rows = buildRows();
        clampScroll(rows);

        int left = contentLeft();
        int top = contentTop();
        int bottom = contentBottom();
        int w = contentWidth();

        c.enableScissor(left, top, left + w, bottom);
        int y = top - (int) scroll;
        for (Row row : rows) {
            int h = row.height();
            if (y + h >= top && y <= bottom) row.draw(c, left, y, w, mx, my);
            y += h;
        }
        c.disableScissor();

        int total = totalHeight(rows);
        int view = bottom - top;
        if (total > view) {
            int barX = px + pw - 13;
            Draw.rounded(c, barX, top, 7, view, 3, FIELD);
            int thumbH = Math.max(16, view * view / total);
            int thumbY = top + (int) ((view - thumbH) * (scroll / (total - view)));
            boolean barHover = barDrag == 1 || in(mx, my, barX - 3, top, 13, view);
            Draw.rounded(c, barX, thumbY, 7, thumbH, 3, barHover ? Draw.ACCENT_HOVER : Draw.ACCENT);
        }

        c.fill(contentLeft(), py + ph - 24, contentLeft() + contentWidth(), py + ph - 23, PANEL_BORDER);
        String footer = listening != null
                ? "Нажми клавишу... (Backspace - убрать, Esc - отмена)"
                : "Клик - вкл/выкл, ПКМ или «...» - настройки. Окно можно тянуть за верх.";
        c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(footer, contentWidth() + 10),
                contentLeft(), py + ph - 18, TEXT_DIM);

        if (popup != null) renderPopup(c, mx, my);

        c.getMatrices().popMatrix();
    }

    private void renderPopup(DrawContext c, int mx, int my) {
        // Сбрасываем накопленное на экран и поднимаем окно настроек выше карточек по глубине
        c.createNewRootLayer();
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(0.0f, 0.0f);
        List<Row> rows = buildPopupRows(popup);
        int[] b = popupBounds(rows);
        clampPopupScroll(rows, b);

        Draw.rounded(c, px, py, pw, ph, 10, 0x90000000);
        Draw.shadow(c, b[0], b[1], b[2], b[3], 8);
        Draw.rounded(c, b[0], b[1], b[2], b[3], 8, Draw.mix(PANEL_BORDER, Draw.ACCENT, 0.35f));
        Draw.rounded(c, b[0] + 1, b[1] + 1, b[2] - 2, b[3] - 2, 7, POPUP_BG);
        Draw.rounded(c, b[0] + 12, b[1] + 1, 26, 2, 1, Draw.ACCENT);

        c.drawTextWithShadow(textRenderer, popup.getName(), b[0] + 12, b[1] + 11, TEXT);
        c.fill(b[0] + 10, b[1] + 25, b[0] + b[2] - 10, b[1] + 26, PANEL_BORDER);
        boolean closeHover = in(mx, my, b[0] + b[2] - 22, b[1] + 6, 16, 16);
        centered(c, "X", b[0] + b[2] - 22, b[1] + 11, 16, closeHover ? RED : TEXT_DIM);

        int rx = b[0] + 6;
        int rTop = b[1] + 30;
        int rBottom = b[1] + b[3] - 8;
        int rw = b[2] - 20;

        c.enableScissor(rx, rTop, rx + rw, rBottom);
        int y = rTop - (int) popupScroll;
        for (Row row : rows) {
            int h = row.height();
            if (y + h >= rTop && y <= rBottom) row.draw(c, rx, y, rw, mx, my);
            y += h;
        }
        c.disableScissor();

        int total = totalHeight(rows);
        int view = rBottom - rTop;
        if (total > view) {
            int barX = b[0] + b[2] - 14;
            Draw.rounded(c, barX, rTop, 7, view, 3, FIELD);
            int thumbH = Math.max(16, view * view / total);
            int thumbY = rTop + (int) ((view - thumbH) * (popupScroll / (total - view)));
            boolean barHover = barDrag == 2 || in(mx, my, barX - 3, rTop, 13, view);
            Draw.rounded(c, barX, thumbY, 7, thumbH, 3, barHover ? Draw.ACCENT_HOVER : Draw.ACCENT);
        }

        c.getMatrices().popMatrix();
    }

    /** Двигает прокрутку по положению мыши на полосе (перетаскивание ЛКМ или ПКМ, палец на телефоне). */
    private void dragBar(int my) {
        if (barDrag == 1) {
            List<Row> rows = buildRows();
            int top = contentTop();
            int view = contentBottom() - top;
            int total = totalHeight(rows);
            if (total > view) {
                int thumbH = Math.max(16, view * view / total);
                double fraction = Math.max(0, Math.min(1, (my - top - thumbH / 2.0) / (view - thumbH)));
                scroll = fraction * (total - view);
            }
        } else if (barDrag == 2 && popup != null) {
            List<Row> rows = buildPopupRows(popup);
            int[] b = popupBounds(rows);
            int top = b[1] + 30;
            int view = b[3] - 38;
            int total = totalHeight(rows);
            if (total > view) {
                int thumbH = Math.max(16, view * view / total);
                double fraction = Math.max(0, Math.min(1, (my - top - thumbH / 2.0) / (view - thumbH)));
                popupScroll = fraction * (total - view);
            }
        }
    }

    private void renderHudEditor(DrawContext c, int mx, int my) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(0.0f, 0.0f);
        c.fill(0, 0, width, height, 0x50000000);

        boolean any = false;
        for (Feature f : FeatureManager.all()) {
            if (!f.isMovable() || !f.isEnabled()) continue;
            int[] b = f.getHudBounds();
            if (b == null) continue;
            any = true;

            boolean active = f == draggingHud || in(mx, my, b[0], b[1], b[2], b[3]);
            int color = active ? Draw.ACCENT_TEXT : Draw.ACCENT;
            c.fill(b[0] - 2, b[1] - 2, b[0] + b[2] + 2, b[1] - 1, color);
            c.fill(b[0] - 2, b[1] + b[3] + 1, b[0] + b[2] + 2, b[1] + b[3] + 2, color);
            c.fill(b[0] - 2, b[1] - 2, b[0] - 1, b[1] + b[3] + 2, color);
            c.fill(b[0] + b[2] + 1, b[1] - 2, b[0] + b[2] + 2, b[1] + b[3] + 2, color);
            String label = f.getName();
            for (Setting s : f.getSettings()) {
                if (s instanceof NumberSetting n && s.getId().equals("scale")) label += "  x" + String.format(java.util.Locale.ROOT, "%.1f", n.get());
            }
            c.drawTextWithShadow(textRenderer, label, b[0], b[1] - 13, Draw.ACCENT_TEXT);
        }

        String hint = any
                ? "Тяни панель мышью, колесо над панелью меняет размер. Профили HUD: Системы > Конфиги 3.0 (часть «Только HUD»)"
                : "Включи «Target HUD» или «Active Potions», чтобы их двигать";
        centered(c, hint, 0, 14, width, TEXT);

        boolean hover = in(mx, my, doneX(), doneY(), 110, 22);
        Draw.rounded(c, doneX(), doneY(), 110, 22, 6, hover ? Draw.ACCENT_HOVER : Draw.ACCENT);
        centered(c, "Готово", doneX(), doneY() + 7, 110, TEXT);

        c.getMatrices().popMatrix();
    }

    // ---------- ввод ----------

        public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX;
        int my = (int) mouseY;

        // режим перемещения
        if (tab == Tab.HUD) {
            if (in(mx, my, doneX(), doneY(), 110, 22)) {
                tab = Tab.COMBAT;
                return true;
            }
            List<Feature> all = FeatureManager.all();
            for (int i = all.size() - 1; i >= 0; i--) {
                Feature f = all.get(i);
                if (!f.isMovable() || !f.isEnabled()) continue;
                int[] b = f.getHudBounds();
                if (b != null && in(mx, my, b[0], b[1], b[2], b[3])) {
                    draggingHud = f;
                    dragAccX = 0;
                    dragAccY = 0;
                    return true;
                }
            }
            return true;
        }

        // окно настроек (модальное)
        if (popup != null) {
            List<Row> rows = buildPopupRows(popup);
            int[] b = popupBounds(rows);
            if (!in(mx, my, b[0], b[1], b[2], b[3]) || in(mx, my, b[0] + b[2] - 22, b[1] + 6, 16, 16)) {
                popup = null;
                listening = null;
                Config.save();
                return true;
            }

            listening = null;
            int rx = b[0] + 6;
            int rTop = b[1] + 30;
            int rBottom = b[1] + b[3] - 8;
            int rw = b[2] - 20;
            if (totalHeight(rows) > rBottom - rTop && in(mx, my, b[0] + b[2] - 17, rTop, 13, rBottom - rTop)) {
                barDrag = 2;
                dragBar(my);
                return true;
            }
            if (my >= rTop && my < rBottom) {
                int y = rTop - (int) popupScroll;
                for (Row row : rows) {
                    int h = row.height();
                    if (my >= y && my < y + h) {
                        row.click(rx, y, rw, mx, my, button);
                        break;
                    }
                    y += h;
                }
            }
            return true;
        }

        // полоса прокрутки основного списка
        {
            int top = contentTop();
            int view = contentBottom() - top;
            if (totalHeight(buildRows()) > view && in(mx, my, px + pw - 16, top, 13, view)) {
                barDrag = 1;
                dragBar(my);
                return true;
            }
        }

        // боковая панель
        Tab clicked = tabAt(mx, my);
        if (clicked != null) {
            tab = clicked;
            scroll = 0;
            listening = null;
            codeFocused = false;
            searchFocused = false;
            return true;
        }

        // перетаскивание окна за верхнюю полосу
        if (in(mx, my, px, py, pw, 34)) {
            draggingPanel = true;
            dragAccX = 0;
            dragAccY = 0;
            return true;
        }

        listening = null;
        codeFocused = false;
        searchFocused = false;
        int left = contentLeft();
        int top = contentTop();
        int w = contentWidth();
        if (mx >= left && mx < left + w && my >= top && my < contentBottom()) {
            int y = top - (int) scroll;
            for (Row row : buildRows()) {
                int h = row.height();
                if (my >= y && my < y + h) {
                    if (row.click(left, y, w, mx, my, button)) return true;
                    break;
                }
                y += h;
            }
        }
        return false;
    }

        public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (barDrag != 0) {
            dragBar((int) mouseY);
            return true;
        }
        if (dragging != null) {
            applySlider((int) mouseX);
            return true;
        }

        if (draggingHud != null) {
            dragAccX += deltaX;
            dragAccY += deltaY;
            int ix = (int) dragAccX;
            int iy = (int) dragAccY;
            dragAccX -= ix;
            dragAccY -= iy;
            if (ix != 0 || iy != 0) draggingHud.moveBy(ix, iy);
            return true;
        }

        if (draggingPanel) {
            dragAccX += deltaX;
            dragAccY += deltaY;
            int ix = (int) dragAccX;
            int iy = (int) dragAccY;
            dragAccX -= ix;
            dragAccY -= iy;
            px = clampInt(px + ix, 0, Math.max(0, width - pw));
            py = clampInt(py + iy, 0, Math.max(0, height - ph));
            panelDX = px - (width - pw) / 2;
            panelDY = py - (height - ph) / 2;
            return true;
        }

        return false;
    }

        public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean handled = dragging != null || draggingHud != null || draggingPanel || barDrag != 0;
        if (handled) {
            barDrag = 0;
            dragging = null;
            draggingHud = null;
            draggingPanel = false;
            Config.save();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (tab == Tab.HUD) {
            List<Feature> all = FeatureManager.all();
            for (int i = all.size() - 1; i >= 0; i--) {
                Feature f = all.get(i);
                if (!f.isMovable() || !f.isEnabled()) continue;
                int[] b = f.getHudBounds();
                if (b == null || !in((int) mouseX, (int) mouseY, b[0], b[1], b[2], b[3])) continue;
                for (Setting s : f.getSettings()) {
                    if (s instanceof NumberSetting n && s.getId().equals("scale")) {
                        n.set(Math.max(0.6, Math.min(2.5, Math.round((n.get() + verticalAmount * 0.1) * 10.0) / 10.0)));
                        Config.save();
                        return true;
                    }
                }
            }
            return true;
        }
        if (popup != null) {
            popupScroll -= verticalAmount * 14;
            List<Row> rows = buildPopupRows(popup);
            clampPopupScroll(rows, popupBounds(rows));
            return true;
        }
        scroll -= verticalAmount * 14;
        clampScroll(buildRows());
        return true;
    }

        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchFocused && tab == Tab.SEARCH) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
            } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchText.isEmpty()) {
                searchText = searchText.substring(0, searchText.length() - 1);
                scroll = 0;
            }
            return true;
        }
        if (codeFocused && tab == Tab.PROFILES) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                codeFocused = false;
            } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!codeText.isEmpty()) codeText = codeText.substring(0, codeText.length() - 1);
            } else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                submitCode();
            } else if (keyCode == GLFW.GLFW_KEY_V && ((modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0)) {
                pasteCode();
            }
            return true;
        }

        if (listening != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || MoonBn.menuKey.matchesKey(new net.minecraft.client.input.KeyInput(keyCode, scanCode, modifiers))) {
                listening = null;
                return true;
            }
            int newKey = (keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE) ? -1 : keyCode;
            if (listening instanceof Feature f) f.setKey(newKey);
            else if (listening instanceof ItemBind b) b.key = newKey;
            listening = null;
            Config.save();
            return true;
        }

        if (MoonBn.menuKey.matchesKey(new net.minecraft.client.input.KeyInput(keyCode, scanCode, modifiers))) {
            close();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (popup != null) {
                popup = null;
                Config.save();
                return true;
            }
            if (tab == Tab.HUD) {
                tab = Tab.COMBAT;
                return true;
            }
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
