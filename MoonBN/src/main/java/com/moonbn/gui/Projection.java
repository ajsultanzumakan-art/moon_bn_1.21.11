package com.moonbn.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/** Простая проекция точки мира на экран (для меток и трассеров). Приблизительная, но для HUD достаточно. */
public final class Projection {
    /** Поправка угла обзора в градусах (например, если при беге рамки смещаются). */
    public static double fovCorrection = 0.0;

    private Projection() {}

    /** Возвращает {x, y} на экране в GUI-координатах или null, если точка позади камеры. */
    public static int[] project(MinecraftClient mc, Vec3d point) {
        if (WorldDraw.ready()) return WorldDraw.toScreen(mc, point);

        Camera camera = mc.gameRenderer.getCamera();
        if (camera == null) return null;

        Vec3d d = point.subtract(camera.getCameraPos());
        double yaw = Math.toRadians(camera.getYaw());
        double pitch = Math.toRadians(camera.getPitch());

        double fx = -Math.sin(yaw) * Math.cos(pitch);
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * Math.cos(pitch);

        double rx = -Math.cos(yaw);
        double rz = -Math.sin(yaw);

        double ux = -Math.sin(yaw) * Math.sin(pitch);
        double uy = Math.cos(pitch);
        double uz = Math.cos(yaw) * Math.sin(pitch);

        double depth = d.x * fx + d.y * fy + d.z * fz;
        if (depth < 0.05) return null;

        double x = d.x * rx + d.z * rz;
        double y = d.x * ux + d.y * uy + d.z * uz;

        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.getFov().getValue() + fovCorrection) / 2.0);
        double aspect = (double) w / h;

        int sx = (int) (w / 2.0 + (x / depth) / (tanHalf * aspect) * (w / 2.0));
        int sy = (int) (h / 2.0 - (y / depth) / tanHalf * (h / 2.0));
        return new int[]{sx, sy};
    }
}
