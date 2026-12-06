package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.hw.Hw;
import com.moonbn.hw.HwData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Formatting;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Таймер событий. Расписание сервера мод не знает и не выдумывает: события ты добавляешь сам командой
 * .событие добавить Название 15м (через 15 минут) или .событие добавить Название 18:30 (каждый день в 18:30).
 */
public class EventTimer extends Feature {
    private static final long MIN = 60_000L;
    private static final int BIT_10 = 1, BIT_5 = 2, BIT_1 = 4, BIT_START = 8;

    private final BooleanSetting n10 = bool("n10", "Уведомлять за 10 минут", true);
    private final BooleanSetting n5 = bool("n5", "Уведомлять за 5 минут", true);
    private final BooleanSetting n1 = bool("n1", "Уведомлять за 1 минуту", true);
    private final BooleanSetting nStart = bool("nstart", "Уведомлять о начале события", true);
    private final BooleanSetting sound = bool("sound", "Звук уведомлений", true);
    private final BooleanSetting showAll = bool("all", "Показывать все события, а не только ближайшее", true);
    private final NumberSetting rows = number("rows", "Сколько событий показывать", 4, 1, 8, 1);
    private final NumberSetting offsetX = number("x", "Положение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Положение по вертикали", 150, 0, 600, 1);
    private final NumberSetting scale = number("scale", "Размер (в процентах)", 100, 50, 200, 10);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (в процентах)", 85, 10, 100, 5);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public EventTimer() {
        super("eventtimer", "Event Timer",
                "Обратный отсчёт до событий, которые ты добавляешь сам: .событие добавить Название 15м "
                        + "или .событие добавить Название 18:30 (каждый день). Список: .событие список. "
                        + "Предупреждает за 10, 5 и 1 минуту и в момент начала.",
                Category.HW);
        setEnabledSilently(true);
    }

    // ---------- управление списком ----------

    public static void add(String name, long atMs, boolean daily, int hour, int minute) {
        HwData.EventItem e = new HwData.EventItem();
        e.name = name;
        e.at = atMs;
        e.daily = daily;
        e.hour = hour;
        e.minute = minute;
        e.notified = passedBits(atMs - System.currentTimeMillis());
        HwData.EVENTS.add(e);
        HwData.save();
    }

    /** Ближайший момент HH:MM по местному времени. */
    public static long nextClock(int hour, int minute) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime at = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);
        if (!at.isAfter(now)) at = at.plusDays(1);
        return at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /** Какие пороги уведомлений уже пройдены, чтобы не слать лишнее сразу после добавления. */
    private static int passedBits(long remaining) {
        int bits = 0;
        if (remaining <= 10 * MIN) bits |= BIT_10;
        if (remaining <= 5 * MIN) bits |= BIT_5;
        if (remaining <= MIN) bits |= BIT_1;
        if (remaining <= 0) bits |= BIT_START;
        return bits;
    }

    // ---------- тик ----------

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || HwData.EVENTS.isEmpty()) return;
        long now = System.currentTimeMillis();
        boolean changed = false;

        for (HwData.EventItem e : new ArrayList<>(HwData.EVENTS)) {
            long remaining = e.at - now;

            if (remaining > 0) {
                if (n10.get() && remaining <= 10 * MIN && (e.notified & BIT_10) == 0) {
                    e.notified |= BIT_10;
                    Hw.alert(e.name + ": осталось 10 минут", Formatting.YELLOW, sound.get());
                }
                if (n5.get() && remaining <= 5 * MIN && (e.notified & BIT_5) == 0) {
                    e.notified |= BIT_5;
                    Hw.alert(e.name + ": осталось 5 минут", Formatting.GOLD, sound.get());
                }
                if (n1.get() && remaining <= MIN && (e.notified & BIT_1) == 0) {
                    e.notified |= BIT_1;
                    Hw.alert(e.name + ": осталась 1 минута", Formatting.RED, sound.get());
                }
            } else if ((e.notified & BIT_START) == 0) {
                e.notified |= BIT_START;
                if (nStart.get()) Hw.alert(e.name + ": началось", Formatting.GREEN, sound.get());
            }

            // через 75 секунд после начала событие завершено: ежедневное переносим на завтра, остальные убираем
            if (remaining < -75_000L) {
                if (e.daily) {
                    e.at = nextClock(e.hour, e.minute);
                    e.notified = passedBits(e.at - now);
                } else {
                    HwData.EVENTS.remove(e);
                }
                changed = true;
            }
        }
        if (changed) HwData.save();
    }

    // ---------- HUD ----------

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return hasBounds ? new int[]{bx, by, bw, bh} : null;
    }

    @Override
    public void moveBy(int dx, int dy) {
        offsetX.set(offsetX.get() + dx);
        offsetY.set(offsetY.get() + dy);
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        List<HwData.EventItem> list = new ArrayList<>(HwData.EVENTS);
        list.sort(Comparator.comparingLong(e -> e.at));
        boolean sample = list.isEmpty();
        if (sample && !MenuScreen.isOpen()) return;

        int count = sample ? 1 : (showAll.get() ? Math.min(rows.getInt(), list.size()) : 1);
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();

        String[] names = new String[count];
        String[] times = new String[count];
        int[] colors = new int[count];
        int widest = tr.getWidth("Таймер событий");
        for (int i = 0; i < count; i++) {
            if (sample) {
                names[i] = "Событий нет";
                times[i] = ".событие";
                colors[i] = 0xFF9096A8;
            } else {
                HwData.EventItem e = list.get(i);
                long remaining = e.at - now;
                names[i] = e.name;
                if (remaining > 0) {
                    times[i] = Hw.clock((remaining + 999) / 1000);
                    colors[i] = remaining > 10 * MIN ? 0xFFFFFFFF : remaining > MIN ? 0xFFFFD155 : 0xFFFF7A59;
                } else if (remaining > -60_000L) {
                    times[i] = "началось";
                    colors[i] = 0xFF55FF77;
                } else {
                    times[i] = "завершено";
                    colors[i] = 0xFF7A7F92;
                }
            }
            widest = Math.max(widest, tr.getWidth(names[i]) + 14 + tr.getWidth(times[i]));
        }

        int w = widest + 18;
        int h = 22 + count * 12 + 4;
        float s = (float) (scale.get() / 100.0);
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Hw.begin(ctx, x, y, s);
        Draw.rounded(ctx, 0, 0, w, h, 6, Hw.background(opacity.getInt()));
        Draw.rounded(ctx, 0, 4, 2, h - 8, 1, Draw.ACCENT);
        ctx.drawTextWithShadow(tr, "Event Timer", 8, 6, Draw.ACCENT_TEXT);
        ctx.fill(8, 17, w - 8, 18, 0xFF2A2140);
        int ry = 22;
        for (int i = 0; i < count; i++) {
            ctx.drawTextWithShadow(tr, names[i], 8, ry, 0xFFE8E4F5);
            ctx.drawTextWithShadow(tr, times[i], w - 8 - tr.getWidth(times[i]), ry, colors[i]);
            ry += 12;
        }
        Hw.end(ctx);

        bx = x;
        by = y;
        bw = Math.round(w * s);
        bh = Math.round(h * s);
        hasBounds = true;
    }

    public static EventTimer instance() {
        return FeatureManager.get("eventtimer") instanceof EventTimer t ? t : null;
    }
}
