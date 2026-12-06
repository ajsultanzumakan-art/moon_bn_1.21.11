package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

/** Границы чанков в 3D: вертикальные линии на углах и горизонтальные кольца через каждые 16 блоков высоты. */
public class ChunkBorders extends Feature {
    private final NumberSetting radius = number("radius", "Сколько чанков вокруг показывать", 1, 0, 3, 1);
    private final NumberSetting height = number("height", "Высота линий (блоки вверх и вниз)", 24, 8, 64, 8);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (в процентах)", 70, 10, 100, 5);
    private final NumberSetting thickness = number("thickness", "Толщина линий", 1.0, 0.5, 4.0, 0.5);
    private final BooleanSetting walls = bool("walls", "Видно сквозь стены", false);

    public ChunkBorders() {
        super("chunkborders", "Chunk Borders",
                "Показывает границы чанков вокруг тебя: вертикальные линии на углах и горизонтальные через каждые 16 блоков. "
                        + "Нужны, чтобы строить по чанкам, считать спавнеры и фермы.",
                Category.VISUAL);
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        WorldDraw.walls(walls.get());
        int cx = Math.floorDiv((int) Math.floor(mc.player.getX()), 16) * 16;
        int cz = Math.floorDiv((int) Math.floor(mc.player.getZ()), 16) * 16;
        double y = mc.player.getY();
        double top = y + height.get();
        double bottom = y - height.get();
        int r = radius.getInt();
        int a = (int) (alpha.get() * 255 / 100);
        double th = thickness.get();
        int major = Lines.withAlpha(Draw.ACCENT_TEXT, a);
        int minor = Lines.withAlpha(0xFFFFFFFF, a / 2);

        for (int dx = -r; dx <= r + 1; dx++) {
            for (int dz = -r; dz <= r + 1; dz++) {
                double x = cx + dx * 16;
                double z = cz + dz * 16;
                boolean current = dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1;
                WorldDraw.line(new Vec3d(x, bottom, z), new Vec3d(x, top, z), current ? major : minor, current ? th * 1.5 : th);
            }
        }
        double first = Math.floor(bottom / 16.0) * 16.0;
        for (double yy = first; yy <= top; yy += 16.0) {
            double x0 = cx - r * 16, x1 = cx + (r + 1) * 16, z0 = cz - r * 16, z1 = cz + (r + 1) * 16;
            WorldDraw.line(new Vec3d(x0, yy, z0), new Vec3d(x1, yy, z0), minor, th);
            WorldDraw.line(new Vec3d(x1, yy, z0), new Vec3d(x1, yy, z1), minor, th);
            WorldDraw.line(new Vec3d(x1, yy, z1), new Vec3d(x0, yy, z1), minor, th);
            WorldDraw.line(new Vec3d(x0, yy, z1), new Vec3d(x0, yy, z0), minor, th);
        }
        // рамка текущего чанка на уровне ног
        double fy = y + 0.05;
        Vec3d a1 = new Vec3d(cx, fy, cz), a2 = new Vec3d(cx + 16, fy, cz), a3 = new Vec3d(cx + 16, fy, cz + 16), a4 = new Vec3d(cx, fy, cz + 16);
        WorldDraw.line(a1, a2, major, th * 1.5);
        WorldDraw.line(a2, a3, major, th * 1.5);
        WorldDraw.line(a3, a4, major, th * 1.5);
        WorldDraw.line(a4, a1, major, th * 1.5);
    }
}
