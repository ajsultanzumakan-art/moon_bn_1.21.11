package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Всплывающие плашки «функция включена/выключена» справа внизу. */
public class Notifications extends Feature {
    private static final List<Entry> ENTRIES = new ArrayList<>();

    private final NumberSetting duration = number("duration", "Время показа (мс)", 2500, 800, 8000, 100);

    private record Entry(String name, boolean on, long time) {}

    public Notifications() {
        super("notifications", "Notifications",
                "Всплывающие плашки справа внизу при включении и выключении функций. Вместо сообщений над хотбаром.",
                Category.VISUAL);
        setEnabledSilently(true);
    }

    /** Вызывается из Feature при включении или выключении. */
    public static void push(Feature feature, boolean on) {
        Feature self = FeatureManager.get("notifications");
        if (self == null || !self.isEnabled() || feature == self) return;
        ENTRIES.add(new Entry(feature.getName(), on, System.currentTimeMillis()));
        while (ENTRIES.size() > 6) ENTRIES.remove(0);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        long life = duration.getInt();
        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();

        Iterator<Entry> it = ENTRIES.iterator();
        while (it.hasNext()) {
            if (now - it.next().time > life) it.remove();
        }

        int index = 0;
        for (int i = ENTRIES.size() - 1; i >= 0; i--) {
            Entry e = ENTRIES.get(i);
            long age = now - e.time;

            String status = e.on ? "включён" : "выключен";
            int w = Math.max(110, mc.textRenderer.getWidth(e.name) + 28);
            int h = 22;

            // выезд справа за 200 мс и уход вправо за последние 250 мс
            double slide = 0;
            if (age < 200) slide = 1.0 - age / 200.0;
            else if (life - age < 250) slide = 1.0 - (life - age) / 250.0;

            int x = screenW - w - 8 + (int) (slide * (w + 16));
            int y = screenH - 70 - index * 26;

            Draw.rounded(ctx, x, y, w, h, 5, 0xE0121218);
            Draw.rounded(ctx, x, y + 3, 2, h - 6, 1, e.on ? 0xFF55FF77 : 0xFFFF5566);
            ctx.drawTextWithShadow(mc.textRenderer, e.name, x + 9, y + 3, 0xFFFFFFFF);
            ctx.drawTextWithShadow(mc.textRenderer, status, x + 9, y + 12, e.on ? 0xFF55FF77 : 0xFFFF5566);
            index++;
        }
    }
}
