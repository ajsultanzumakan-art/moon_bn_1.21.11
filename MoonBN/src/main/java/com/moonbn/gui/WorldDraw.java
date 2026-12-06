package com.moonbn.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Настоящая отрисовка в 3D-мире. Функции кладут линии и грани в буфер (onWorld), после этого всё рисуется за один
 * проход: плавно по кадрам (позиции сглажены), с настоящей перспективой. Линии рисуются лентами нужной толщины.
 * Здесь же сохраняется матрица камеры, по ней Projection точно переводит точки мира на экран для меток.
 */
public final class WorldDraw {
    private static final class Buf {
        float[] v = new float[4096];
        int[] c = new int[1024];
        int n;

        void clear() { n = 0; }

        void add(double x, double y, double z, int color) {
            // 3D-вывод отключён в сборке 1.21.11
        }
    }

    private static final Buf WALLS = new Buf();   // рисуется поверх всего (сквозь стены)
    private static final Buf SOLID = new Buf();   // рисуется с проверкой глубины
    private static Buf cur = WALLS;

    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJ = new Matrix4f();
    private static final Matrix4f MVP = new Matrix4f();
    private static final Vector4f TMP = new Vector4f();

    private static Vec3d cam = Vec3d.ZERO;
    private static float delta = 1.0f;
    private static double pixelWorld;   // размер одного пикселя в мире на расстоянии 1 блок
    private static double pixelScale = 1.0;
    private static long readyAt;

    private WorldDraw() {}

    public static void register() {
    }

    // ---------- состояние кадра ----------

    public static boolean ready() {
        return System.currentTimeMillis() - readyAt < 120;
    }

    public static float delta() {
        return delta;
    }

    public static Vec3d camera() {
        return cam;
    }

    /** Сглаженная позиция сущности для текущего кадра. */
    public static Vec3d pos(Entity e) {
        return e.getLerpedPos(delta);
    }

    /** Сглаженный бокс сущности для текущего кадра. */
    public static Box box(Entity e) {
        Vec3d p = pos(e);
        return e.getBoundingBox().offset(p.x - e.getX(), p.y - e.getY(), p.z - e.getZ());
    }

    /** Точный перевод точки мира в координаты экрана (масштаб интерфейса). Null, если точка позади камеры. */
    public static int[] toScreen(MinecraftClient mc, Vec3d p) {
        TMP.set((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z), 1.0f);
        MVP.transform(TMP);
        if (TMP.w < 0.05f) return null;
        float nx = TMP.x / TMP.w;
        float ny = TMP.y / TMP.w;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        return new int[]{(int) ((nx * 0.5f + 0.5f) * w), (int) ((0.5f - ny * 0.5f) * h)};
    }

    // ---------- кадр ----------
    // 1.21.11: рендер мира Mojang переписал (WorldRenderEvents удалены), поэтому 3D-слой временно не рисуется.
    // Модули продолжают вызывать этот API, но геометрия никуда не уходит; метки и рамки 2D работают через Projection.

    // ---------- примитивы ----------

    /** true: рисовать сквозь стены, false: прятать за блоками. */
    public static void walls(boolean throughWalls) {
        cur = throughWalls ? WALLS : SOLID;
    }

    /** Четырёхугольник. Цвета у вершин могут отличаться, так получается градиент. */
    public static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int ca, int cb, int cc, int cd) {
        cur.add(a.x - cam.x, a.y - cam.y, a.z - cam.z, ca);
        cur.add(b.x - cam.x, b.y - cam.y, b.z - cam.z, cb);
        cur.add(c.x - cam.x, c.y - cam.y, c.z - cam.z, cc);
        cur.add(d.x - cam.x, d.y - cam.y, d.z - cam.z, cd);
    }

    public static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        quad(a, b, c, d, color, color, color, color);
    }

    public static void triangle(Vec3d a, Vec3d b, Vec3d c, int ca, int cb, int cc) {
        quad(a, b, c, c, ca, cb, cc, cc);
    }

    /** Линия-лента толщиной в пикселях, всегда повёрнута лицом к камере. */
    public static void line(Vec3d a, Vec3d b, int color, double px) {
        line(a, b, color, color, px);
    }

    public static void line(Vec3d a, Vec3d b, int ca, int cb, double px) {
        double ax = a.x - cam.x, ay = a.y - cam.y, az = a.z - cam.z;
        double bx = b.x - cam.x, by = b.y - cam.y, bz = b.z - cam.z;
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double mx = (ax + bx) * 0.5, my = (ay + by) * 0.5, mz = (az + bz) * 0.5;
        double dist = Math.sqrt(mx * mx + my * my + mz * mz);
        if (dist < 0.05) return;
        double sx = dy * mz - dz * my;
        double sy = dz * mx - dx * mz;
        double sz = dx * my - dy * mx;
        double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1.0e-9) return;
        double half = px * pixelScale * 0.5 * pixelWorld * dist / len;
        sx *= half;
        sy *= half;
        sz *= half;
        cur.add(ax + sx, ay + sy, az + sz, ca);
        cur.add(ax - sx, ay - sy, az - sz, ca);
        cur.add(bx - sx, by - sy, bz - sz, cb);
        cur.add(bx + sx, by + sy, bz + sz, cb);
    }

    /** Заливка бокса (шесть граней). */
    public static void fillBox(Box b, int color) {
        Vec3d[] p = corners(b);
        int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int[] f : faces) quad(p[f[0]], p[f[1]], p[f[2]], p[f[3]], color);
    }

    /** Двенадцать рёбер бокса. */
    public static void outlineBox(Box b, int color, double px) {
        Vec3d[] p = corners(b);
        int[][] edges = {{0, 1}, {1, 3}, {3, 2}, {2, 0}, {4, 5}, {5, 7}, {7, 6}, {6, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] e : edges) line(p[e[0]], p[e[1]], color, px);
    }

    /** Только углы бокса: из каждого угла выходят три коротких отрезка. */
    public static void cornerBox(Box b, int color, double px, double fraction) {
        Vec3d[] p = corners(b);
        int[][] near = {{1, 2, 4}, {0, 3, 5}, {0, 3, 6}, {1, 2, 7}, {0, 5, 6}, {1, 4, 7}, {2, 4, 7}, {3, 5, 6}};
        for (int i = 0; i < 8; i++) {
            for (int j : near[i]) {
                Vec3d to = p[i].add(p[j].subtract(p[i]).multiply(fraction));
                line(p[i], to, color, px);
            }
        }
    }

    /** Угол i: бит 0 это x, бит 1 это z, бит 2 это y. */
    private static Vec3d[] corners(Box b) {
        Vec3d[] p = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            p[i] = new Vec3d((i & 1) == 0 ? b.minX : b.maxX, (i & 4) == 0 ? b.minY : b.maxY, (i & 2) == 0 ? b.minZ : b.maxZ);
        }
        return p;
    }

    /** Кольцо в горизонтальной плоскости. */
    public static void ring(Vec3d center, double radius, int color, double px, int segments, double startAngle) {
        Vec3d prev = null;
        for (int i = 0; i <= segments; i++) {
            double a = startAngle + i * Math.PI * 2.0 / segments;
            Vec3d p = new Vec3d(center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius);
            if (prev != null) line(prev, p, color, px);
            prev = p;
        }
    }
}
