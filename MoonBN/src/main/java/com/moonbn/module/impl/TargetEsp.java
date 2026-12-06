package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Таргет-ESP: отмечает текущую цель (ту, что в ТаргетХУД) кольцом, рамкой или ромбом над головой. */
public class TargetEsp extends Feature {
    private final NumberSetting mode = number("mode", "Вид: 1 кольцо, 2 рамка, 3 ромб над головой", 1, 1, 3, 1);
    private final NumberSetting seconds = number("seconds", "Показывать секунд после удара", 6, 1, 20, 1);
    private final NumberSetting color = number("color", "Цвет: 1 по здоровью, 2 акцент, 3 красный, 4 белый", 1, 1, 4, 1);
    private final NumberSetting segments = number("segments", "Плавность кольца (число точек)", 28, 12, 60, 4);

    private final NumberSetting size = number("size", "Размер (множитель)", 1.0, 0.5, 2.5, 0.1);
    private final NumberSetting speed = number("speed", "Скорость анимации", 1.0, 0.2, 4.0, 0.2);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (в процентах)", 100, 10, 100, 5);
    private final NumberSetting thickness = number("thickness", "Толщина линий", 1.5, 0.5, 4, 0.5);
    private final BooleanSetting walls = bool("walls", "Видно сквозь стены", true);

    public TargetEsp() {
        super("targetesp", "Target ESP",
                "Отмечает цель, которую ты бьёшь или на которую наведён ТаргетАим: бегающее по телу кольцо, рамка или ромб "
                        + "над головой. Цвет по здоровью, акцентный, красный или белый.",
                Category.VISUAL);
    }

    private int pickColor(LivingEntity t) {
        return switch (color.getInt()) {
            case 2 -> Draw.ACCENT_TEXT;
            case 3 -> 0xFFFF5566;
            case 4 -> 0xFFFFFFFF;
            default -> {
                float f = Math.max(0f, Math.min(1f, t.getHealth() / Math.max(1f, t.getMaxHealth())));
                yield f > 0.5f ? 0xFF55FF77 : f > 0.25f ? 0xFFFFD84D : 0xFFFF5566;
            }
        };
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        LivingEntity t = TargetHud.current(seconds.get());
        if (t == null || t == mc.player) return;

        WorldDraw.walls(walls.get());
        int base = pickColor(t);
        int a = (int) (alpha.get() * 255 / 100);
        double th = thickness.get();
        double time = ((System.currentTimeMillis() * speed.get()) % 2400.0) / 2400.0;
        Vec3d at = WorldDraw.pos(t);
        double w = t.getWidth();
        double h = t.getHeight();

        switch (mode.getInt()) {
            case 2 -> {
                Box b = WorldDraw.box(t).expand(0.03 * size.get());
                WorldDraw.fillBox(b, Lines.withAlpha(base, a / 5));
                WorldDraw.outlineBox(b, Lines.withAlpha(base, a), th);
            }
            case 3 -> {
                // вращающийся ромб над головой
                double s = 0.22 * size.get();
                double y = at.y + h + 0.55 + Math.sin(time * Math.PI * 2) * 0.08;
                double rot = time * Math.PI * 2;
                Vec3d top = new Vec3d(at.x, y + s * 1.3, at.z);
                Vec3d bottom = new Vec3d(at.x, y - s * 1.3, at.z);
                Vec3d[] ring = new Vec3d[4];
                for (int i = 0; i < 4; i++) {
                    double ang = rot + i * Math.PI / 2;
                    ring[i] = new Vec3d(at.x + Math.cos(ang) * s, y, at.z + Math.sin(ang) * s);
                }
                for (int i = 0; i < 4; i++) {
                    Vec3d p = ring[i], q = ring[(i + 1) % 4];
                    int dark = Lines.withAlpha(base, a / 2);
                    WorldDraw.triangle(top, p, q, Lines.withAlpha(base, a), dark, dark);
                    WorldDraw.triangle(bottom, q, p, Lines.withAlpha(base, a), dark, dark);
                    WorldDraw.line(p, q, Lines.withAlpha(base, a), th * 0.7);
                    WorldDraw.line(top, p, Lines.withAlpha(base, a), th * 0.7);
                    WorldDraw.line(bottom, p, Lines.withAlpha(base, a), th * 0.7);
                }
            }
            default -> {
                // кольцо ходит вверх и вниз по телу, за ним тянется хвост из угасающих лент
                double radius = (w * 0.9 + 0.1) * size.get();
                double y = at.y + (0.5 - 0.5 * Math.cos(time * Math.PI * 2)) * h;
                int n = segments.getInt();
                double spin = time * Math.PI * 4;
                for (int layer = 0; layer < 3; layer++) {
                    double yy = y - layer * 0.07 * h;
                    if (yy < at.y) continue;
                    int la = a / (1 + layer * 2);
                    Vec3d prev = null;
                    for (int i = 0; i <= n; i++) {
                        double ang = spin + i * Math.PI * 2.0 / n;
                        Vec3d p = new Vec3d(at.x + Math.cos(ang) * radius, yy, at.z + Math.sin(ang) * radius);
                        if (prev != null) WorldDraw.line(prev, p, Lines.withAlpha(base, la), th * (1.6 - layer * 0.3));
                        prev = p;
                    }
                }
            }
        }
    }
}
