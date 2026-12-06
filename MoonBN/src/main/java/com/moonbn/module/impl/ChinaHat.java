package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Китайская шляпа над головой: конус из колец и линий от острия к краю. Рисуется на экране по проекции
 * мировых точек, поэтому видна и сквозь стены (настоящей глубины у такого рисунка нет).
 */
public class ChinaHat extends Feature {
    private final NumberSetting size = number("size", "Радиус шляпы (блоки)", 0.55, 0.2, 1.5, 0.05);
    private final NumberSetting height = number("height", "Высота шляпы (блоки)", 0.35, 0.1, 1.0, 0.05);
    private final NumberSetting lift = number("lift", "Подъём над головой (блоки)", 0.0, -0.2, 0.5, 0.05);
    private final NumberSetting colorMode = number("color", "Цвет: 1 акцентный, 2 радуга, 3 свой тон, 4 белый", 1, 1, 4, 1);
    private final NumberSetting hue = number("hue", "Свой тон (0–360)", 280, 0, 360, 5);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (в процентах)", 80, 10, 100, 5);
    private final NumberSetting thickness = number("thickness", "Толщина линий", 1, 1, 3, 1);
    private final NumberSetting fill = number("fill", "Заливка конуса (процентов, 0 = только контур)", 35, 0, 100, 5);
    private final NumberSetting spokes = number("spokes", "Плавность конуса (число граней)", 24, 8, 64, 2);
    private final NumberSetting rings = number("rings", "Количество колец", 3, 1, 6, 1);
    private final NumberSetting spin = number("spin", "Скорость вращения (0 = стоит)", 40, 0, 200, 10);
    private final BooleanSetting self = bool("self", "Шляпа на мне", true);
    private final BooleanSetting firstPerson = bool("firstperson", "Показывать и от первого лица", false);
    private final BooleanSetting others = bool("others", "Шляпы на других игроках", false);
    private final BooleanSetting friendsOn = bool("friends", "Шляпы на друзьях", true);
    private final NumberSetting range = number("range", "Дальность для других игроков", 24, 4, 64, 2);

    public ChinaHat() {
        super("chinahat", "China Hat",
                "Конус над головой в 3D-мире: радиус, высота, цвет (акцент, радуга, свой тон), прозрачность, толщина линий, число "
                        + "линий и колец, вращение. Можно на себе и на других игроках. Рисуется в мире и скрыта "
                        + "за блоками.",
                Category.VISUAL);
    }

    private int color(float t, int a) {
        return switch (colorMode.getInt()) {
            case 2 -> Lines.hsv(t, 0.75f, 1.0f, a);
            case 3 -> Lines.hsv((float) (hue.get() / 360.0), 0.8f, 1.0f, a);
            case 4 -> Lines.withAlpha(0xFFFFFFFF, a);
            default -> Lines.withAlpha(Draw.ACCENT_TEXT, a);
        };
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity me = mc.player;
        if (me == null || mc.world == null) return;
        WorldDraw.walls(false);

        if (self.get() && (firstPerson.get() || !mc.options.getPerspective().isFirstPerson())) {
            draw(me);
        }
        if (others.get() || friendsOn.get()) {
            int drawn = 0;
            for (PlayerEntity other : mc.world.getPlayers()) {
                if (other == me || other.isSpectator() || other.isInvisible()) continue;
                boolean friend = com.moonbn.friends.FriendManager.isFriend(other.getName().getString());
                if (friend ? !friendsOn.get() : !others.get()) continue;
                if (me.distanceTo(other) > range.get() * FpsBoost.rangeScale()) continue;
                draw(other);
                if (++drawn >= 12) break;
            }
        }
    }

    private void draw(PlayerEntity p) {
        double time = (System.currentTimeMillis() % 100000L) / 1000.0;
        double rot = time * Math.toRadians(spin.get());
        Vec3d at = WorldDraw.pos(p);
        double baseY = at.y + p.getHeight() + lift.get();
        double r = size.get();
        double h = height.get();
        int a = (int) (alpha.get() * 255 / 100);
        int fillA = (int) (a * fill.get() / 100.0);
        double th = thickness.get();

        int n = spokes.getInt();
        Vec3d apex = new Vec3d(at.x, baseY + h, at.z);
        Vec3d prev = null;
        int prevCol = 0;
        for (int i = 0; i <= n; i++) {
            double ang = rot + i * Math.PI * 2.0 / n;
            Vec3d edge = new Vec3d(at.x + Math.cos(ang) * r, baseY, at.z + Math.sin(ang) * r);
            int col = color((float) i / n + (float) time * 0.2f, a);
            if (prev != null) {
                if (fillA > 0) {
                    WorldDraw.triangle(apex, prev, edge, Lines.withAlpha(prevCol, fillA / 2), Lines.withAlpha(prevCol, fillA), Lines.withAlpha(col, fillA));
                }
                WorldDraw.line(prev, edge, prevCol, col, th);
            }
            prev = edge;
            prevCol = col;
        }
        // внутренние кольца
        int ringCount = rings.getInt();
        for (int k = 1; k < ringCount; k++) {
            double t = (double) k / ringCount;
            Vec3d c = new Vec3d(at.x, baseY + h * t, at.z);
            WorldDraw.ring(c, r * (1.0 - t), color((float) t, a / 2), th * 0.7, 28, rot);
        }
        // линии от острия
        int lines = Math.min(n, 12);
        for (int i = 0; i < lines; i++) {
            double ang = rot + i * Math.PI * 2.0 / lines;
            Vec3d edge = new Vec3d(at.x + Math.cos(ang) * r, baseY, at.z + Math.sin(ang) * r);
            WorldDraw.line(edge, apex, color((float) i / lines + (float) time * 0.2f, a / 2), th * 0.7);
        }
    }
}
