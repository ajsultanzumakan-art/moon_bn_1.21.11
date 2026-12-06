package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Следы: линия, которую ты оставляешь за собой при движении. Плавно гаснет к старому концу. */
public class Breadcrumbs extends Feature {
    private final NumberSetting length = number("length", "Длина следа (точки)", 80, 10, 300, 10);
    private final NumberSetting interval = number("interval", "Пауза между точками (тики)", 2, 1, 10, 1);
    private final NumberSetting colorMode = number("color", "Цвет: 1 акцентный, 2 радуга, 3 свой тон, 4 белый", 1, 1, 4, 1);
    private final NumberSetting hue = number("hue", "Свой тон (0–360)", 200, 0, 360, 5);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (в процентах)", 85, 10, 100, 5);
    private final NumberSetting thickness = number("thickness", "Толщина линии", 2, 1, 3, 1);

    private final List<Vec3d> points = new ArrayList<>();
    private int tick;

    public Breadcrumbs() {
        super("breadcrumbs", "Breadcrumbs",
                "Рисует за тобой линию пройденного пути. Настраиваются длина, частота точек, цвет (акцент, радуга, "
                        + "свой тон, белый), прозрачность и толщина. Старый конец плавно гаснет.",
                Category.VISUAL);
    }

    @Override
    protected void onDisable() {
        points.clear();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        if (++tick % interval.getInt() != 0) return;
        Vec3d now = new Vec3d(p.getX(), p.getY() + 0.05, p.getZ());
        if (!points.isEmpty() && points.get(points.size() - 1).squaredDistanceTo(now) < 0.0025) return;
        points.add(now);
        while (points.size() > length.getInt()) points.remove(0);
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (points.size() < 1 || mc.player == null) return;
        WorldDraw.walls(false);

        int n = points.size();
        int baseAlpha = (int) (alpha.get() * 255 / 100);
        double th = thickness.get() * 1.5;
        Vec3d now = WorldDraw.pos(mc.player).add(0, 0.05, 0);
        Vec3d prev = null;
        float prevFade = 0f;
        for (int i = 0; i <= n; i++) {
            Vec3d pt = i < n ? points.get(i) : now;
            float fade = (float) (i + 1) / (n + 1);
            if (prev != null) {
                WorldDraw.line(prev, pt, tint(prevFade, (int) (baseAlpha * prevFade)), tint(fade, (int) (baseAlpha * fade)), th);
            }
            prev = pt;
            prevFade = fade;
        }
    }

    private int tint(float fade, int a) {
        return switch (colorMode.getInt()) {
            case 2 -> Lines.hsv(fade, 0.7f, 1.0f, a);
            case 3 -> Lines.hsv((float) (hue.get() / 360.0), 0.8f, 1.0f, a);
            case 4 -> Lines.withAlpha(0xFFFFFFFF, a);
            default -> Lines.withAlpha(Draw.ACCENT_TEXT, a);
        };
    }
}
