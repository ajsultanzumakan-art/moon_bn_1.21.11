package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.hw.Hw;
import com.moonbn.hw.HwData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Стафф онлайн: следит за списком игроков (таб) и показывает тех, у кого ник или префикс совпадает с твоим списком.
 * Список задаётся командой .стафф добавить ник или часть префикса, например .стафф добавить админ
 */
public class StaffOnline extends Feature {
    private final BooleanSetting notify = bool("notify", "Сообщать, когда стафф заходит и выходит", true);
    private final BooleanSetting sound = bool("sound", "Звук уведомлений", true);
    private final BooleanSetting hud = bool("hud", "Показывать список на экране", true);
    private final NumberSetting offsetX = number("x", "Положение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Положение по вертикали", 120, 0, 600, 1);
    private final NumberSetting scale = number("scale", "Размер (в процентах)", 100, 50, 200, 10);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (в процентах)", 85, 10, 100, 5);

    private final Set<String> online = new HashSet<>();
    private List<String> shown = new ArrayList<>();
    private boolean ready;
    private int tick;
    private int bx, by, bw, bh;
    private boolean hasBounds;

    public StaffOnline() {
        super("staffonline", "Staff List",
                "Показывает, кто из администрации сейчас на сервере, и пишет, когда они заходят или выходят. "
                        + "Ищет по списку игроков (таб): совпадение ника или префикса с твоим списком. "
                        + "Список: .стафф добавить админ, .стафф список, .стафф удалить админ. Скрытых игроков не видно.",
                Category.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        ready = false;
        online.clear();
        shown = new ArrayList<>();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        if (++tick % 20 != 0) return;

        Set<String> now = new HashSet<>();
        List<String> display = new ArrayList<>();
        for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
            String name = entry.getProfile().name();
            String tab = mc.inGameHud.getPlayerListHud().getPlayerName(entry).getString();
            if (matches(name, tab)) {
                now.add(name);
                display.add(tab);
            }
        }

        if (ready && notify.get()) {
            for (String name : now) {
                if (!online.contains(name)) Hw.alert("Стафф зашёл: " + name, Formatting.RED, sound.get());
            }
            for (String name : online) {
                if (!now.contains(name)) Hw.alert("Стафф вышел: " + name, Formatting.YELLOW, sound.get());
            }
        }
        online.clear();
        online.addAll(now);
        shown = display;
        ready = true;
    }

    private static boolean matches(String name, String tab) {
        String lowerName = name.toLowerCase(Locale.ROOT);
        String lowerTab = tab.toLowerCase(Locale.ROOT);
        for (String entry : HwData.STAFF) {
            String e = entry.toLowerCase(Locale.ROOT);
            if (e.isEmpty()) continue;
            if (lowerName.equals(e) || lowerTab.contains(e)) return true;
        }
        return false;
    }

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
        if (!hud.get()) return;
        boolean menu = MenuScreen.isOpen();
        List<String> lines = new ArrayList<>(shown);
        if (lines.isEmpty()) {
            if (!menu) return;
            lines.add(HwData.STAFF.isEmpty() ? "Список пуст: .стафф добавить" : "Стаффа нет в таблице");
        }
        if (lines.size() > 8) lines = lines.subList(0, 8);

        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        int widest = tr.getWidth("StaffList");
        for (String line : lines) widest = Math.max(widest, tr.getWidth(line));
        int w = widest + 18;
        int h = 22 + lines.size() * 12 + 4;
        float s = (float) (scale.get() / 100.0);
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Hw.begin(ctx, x, y, s);
        Draw.rounded(ctx, 0, 0, w, h, 6, Hw.background(opacity.getInt()));
        Draw.rounded(ctx, 0, 4, 2, h - 8, 1, 0xFFFF5566);
        ctx.drawTextWithShadow(tr, "StaffList", 8, 6, Draw.ACCENT_TEXT);
        ctx.fill(8, 17, w - 8, 18, 0xFF2A2140);
        int ry = 22;
        for (String line : lines) {
            ctx.drawTextWithShadow(tr, line, 8, ry, 0xFFE8E4F5);
            ry += 12;
        }
        Hw.end(ctx);

        bx = x;
        by = y;
        bw = Math.round(w * s);
        bh = Math.round(h * s);
        hasBounds = true;
    }
}
