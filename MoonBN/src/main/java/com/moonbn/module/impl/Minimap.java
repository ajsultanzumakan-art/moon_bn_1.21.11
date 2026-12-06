package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.gui.Draw;
import com.moonbn.gui.Projection;
import com.moonbn.map.Waypoints;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.List;

/**
 * Мини-карта сверху: рельеф вокруг, вода с глубиной, игроки и метки. Игрок всегда в центре, карта едет плавно.
 * Клавиша функции ставит метку там, куда смотрит прицел (повторное нажатие рядом с меткой удаляет её).
 */
public class Minimap extends Feature {
    /** Запас рельефа за краем карты, чтобы она не обрывалась при движении. */
    private static final int MARGIN = 6;

    private final NumberSetting radius = number("radius", "Радиус карты (блоки)", 24, 12, 48, 4);
    private final NumberSetting size = number("size", "Размер карты", 110, 64, 180, 4);
    private final BooleanSetting players = bool("players", "Показывать игроков", true);
    private final BooleanSetting mobs = bool("mobs", "Показывать враждебных мобов", false);
    private final BooleanSetting names = bool("names", "Подписи меток на карте", true);
    private final BooleanSetting world = bool("world", "Показывать метки в мире", true);
    private final NumberSetting offsetX = number("x", "Смещение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Смещение по вертикали", 30, 0, 600, 1);

    private int[] colors = new int[0];
    private int sampledRadius;
    private int centerX, centerZ;
    private int ticks;
    private int bx, by, bw, bh;
    private boolean hasBounds;

    public Minimap() {
        super("minimap", "Minimap",
                "Карта сверху вокруг тебя. Назначь клавишу: нажатие ставит метку там, куда смотрит прицел "
                        + "(нажатие рядом с меткой убирает её). Ещё: .gps X Z, .метка имя, .метка удалить имя.",
                Category.VISUAL);
    }

    @Override
    public boolean hasCustomBind() {
        return true;
    }

    @Override
    public void onBindPressed(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        int x = (int) Math.floor(player.getX());
        int y = (int) Math.floor(player.getY());
        int z = (int) Math.floor(player.getZ());
        HitResult hit = player.raycast(256.0, 1.0f, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = block.getBlockPos();
            x = pos.getX();
            y = pos.getY() + 1;
            z = pos.getZ();
        }

        if (Waypoints.removeNear(x, z, 4)) {
            player.sendMessage(Text.literal("moon_bn > Метка удалена").formatted(Formatting.YELLOW), true);
        } else {
            Waypoints.Waypoint w = Waypoints.add(null, x, y, z);
            player.sendMessage(Text.literal("moon_bn > Метка «" + w.name + "»: " + x + " " + y + " " + z)
                    .formatted(Formatting.GREEN), true);
        }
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

    // ---------- выборка рельефа ----------

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        int r = radius.getInt();
        int px = (int) Math.floor(player.getX());
        int pz = (int) Math.floor(player.getZ());
        boolean moved = Math.abs(px - centerX) > MARGIN - 2 || Math.abs(pz - centerZ) > MARGIN - 2;
        if (colors.length == 0 || sampledRadius != r || moved || ++ticks >= 20) {
            ticks = 0;
            sample(mc.world, player, r);
        }
    }

    private static int shade(int rgb, float factor) {
        int r = MathHelper.clamp((int) (((rgb >> 16) & 255) * factor), 0, 255);
        int g = MathHelper.clamp((int) (((rgb >> 8) & 255) * factor), 0, 255);
        int b = MathHelper.clamp((int) ((rgb & 255) * factor), 0, 255);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void sample(ClientWorld w, ClientPlayerEntity player, int r) {
        int rs = r + MARGIN;
        int n = rs * 2;
        int[] heights = new int[n * n];
        int[] result = new int[n * n];
        centerX = (int) Math.floor(player.getX());
        centerZ = (int) Math.floor(player.getZ());
        sampledRadius = r;
        boolean ceiling = w.getDimension().hasCeiling();
        int playerY = (int) Math.floor(player.getY());
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int iz = 0; iz < n; iz++) {
            for (int ix = 0; ix < n; ix++) {
                int bxw = centerX - rs + ix;
                int bzw = centerZ - rs + iz;
                int i = iz * n + ix;
                if (!w.isChunkLoaded(bxw >> 4, bzw >> 4)) {
                    heights[i] = Integer.MIN_VALUE;
                    continue;
                }

                int top;
                if (ceiling) {
                    top = w.getBottomY();
                    for (int y = playerY + 4; y > w.getBottomY(); y--) {
                        pos.set(bxw, y - 1, bzw);
                        if (!w.getBlockState(pos).isAir()) {
                            top = y;
                            break;
                        }
                    }
                } else {
                    top = w.getTopY(Heightmap.Type.WORLD_SURFACE, bxw, bzw);
                }
                heights[i] = top;

                pos.set(bxw, top - 1, bzw);
                BlockState state = w.getBlockState(pos);
                if (state.isAir()) continue;
                MapColor map = state.getMapColor(w, pos);
                int rgb = map.color;
                if (rgb == 0) continue;

                // вода темнее с глубиной
                float factor = 1.0f;
                if (state.getFluidState().isOf(Fluids.WATER) || state.getFluidState().isOf(Fluids.FLOWING_WATER)) {
                    int depth = 1;
                    while (depth < 14) {
                        pos.set(bxw, top - 1 - depth, bzw);
                        if (!w.getBlockState(pos).getFluidState().isOf(Fluids.WATER)) break;
                        depth++;
                    }
                    factor = 1.05f - Math.min(0.5f, depth * 0.04f);
                } else {
                    // рельеф: освещение с северо-запада, сравниваем с соседями
                    int light = 0;
                    if (iz > 0 && heights[i - n] != Integer.MIN_VALUE) light += Integer.signum(top - heights[i - n]);
                    if (ix > 0 && heights[i - 1] != Integer.MIN_VALUE) light += Integer.signum(top - heights[i - 1]);
                    factor = MathHelper.clamp(1.0f + 0.11f * light, 0.76f, 1.22f);
                }
                result[i] = shade(rgb, factor);
            }
        }
        colors = result;
    }

    // ---------- отрисовка ----------

    private static void triangle(DrawContext ctx, double tipX, double tipY, double leftX, double leftY,
                                 double rightX, double rightY, int color) {
        int minX = (int) Math.floor(Math.min(tipX, Math.min(leftX, rightX)));
        int maxX = (int) Math.ceil(Math.max(tipX, Math.max(leftX, rightX)));
        int minY = (int) Math.floor(Math.min(tipY, Math.min(leftY, rightY)));
        int maxY = (int) Math.ceil(Math.max(tipY, Math.max(leftY, rightY)));
        double d = (leftY - rightY) * (tipX - rightX) + (rightX - leftX) * (tipY - rightY);
        if (Math.abs(d) < 1.0e-6) return;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                double a = ((leftY - rightY) * (x + 0.5 - rightX) + (rightX - leftX) * (y + 0.5 - rightY)) / d;
                double b = ((rightY - tipY) * (x + 0.5 - rightX) + (tipX - rightX) * (y + 0.5 - rightY)) / d;
                double c = 1.0 - a - b;
                if (a >= 0 && b >= 0 && c >= 0) ctx.fill(x, y, x + 1, y + 1, color);
            }
        }
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || colors.length == 0) return;

        int r = sampledRadius;
        int rs = r + MARGIN;
        int n = rs * 2;
        int cell = Math.max(1, size.getInt() / (r * 2));
        int mapSize = cell * r * 2;
        int half = mapSize / 2;
        int x = offsetX.getInt();
        int y = offsetY.getInt();
        int mapCx = x + half;
        int mapCy = y + half;

        // рамка
        Draw.shadow(ctx, x - 3, y - 3, mapSize + 6, mapSize + 20, 6);
        Draw.rounded(ctx, x - 3, y - 3, mapSize + 6, mapSize + 20, 7, Draw.mix(0xFF2A2A3A, Draw.ACCENT, 0.4f));
        Draw.rounded(ctx, x - 2, y - 2, mapSize + 4, mapSize + 18, 6, 0xF0101018);
        ctx.fill(x, y, x + mapSize, y + mapSize, 0xFF0A0A10);

        // рельеф: рисуем со сдвигом, чтобы игрок всегда был в центре
        int originX = mapCx - (int) ((player.getX() - (centerX - rs)) * cell);
        int originY = mapCy - (int) ((player.getZ() - (centerZ - rs)) * cell);

        ctx.enableScissor(x, y, x + mapSize, y + mapSize);

        int rowStart = Math.max(0, (y - originY) / cell - 1);
        int rowEnd = Math.min(n, (y + mapSize - originY) / cell + 2);
        int colStart = Math.max(0, (x - originX) / cell - 1);
        int colEnd = Math.min(n, (x + mapSize - originX) / cell + 2);
        for (int iz = rowStart; iz < rowEnd; iz++) {
            int ix = colStart;
            while (ix < colEnd) {
                int color = colors[iz * n + ix];
                if (color == 0) {
                    ix++;
                    continue;
                }
                int start = ix;
                while (ix < colEnd && colors[iz * n + ix] == color) ix++;
                ctx.fill(originX + start * cell, originY + iz * cell, originX + ix * cell, originY + (iz + 1) * cell, color);
            }
        }

        // игроки и мобы
        for (Entity entity : mc.world.getEntities()) {
            if (entity == player) continue;
            int color;
            if (entity instanceof PlayerEntity other && players.get() && !other.isSpectator()) {
                color = FriendManager.isFriend(other.getName().getString()) ? 0xFF55FF77 : 0xFFFF5566;
            } else if (entity instanceof Monster && mobs.get()) {
                color = 0xFFFFAA33;
            } else {
                continue;
            }
            int sx = mapCx + (int) ((entity.getX() - player.getX()) * cell);
            int sy = mapCy + (int) ((entity.getZ() - player.getZ()) * cell);
            if (sx < x + 3 || sy < y + 3 || sx > x + mapSize - 4 || sy > y + mapSize - 4) continue;
            ctx.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFF000000);
            ctx.fill(sx - 1, sy - 1, sx + 2, sy + 2, color);
        }

        // метки: за краем карты прижимаются к границе и показывают направление
        List<Waypoints.Waypoint> points = Waypoints.here();
        for (Waypoints.Waypoint wp : points) {
            int rawX = mapCx + (int) ((wp.x + 0.5 - player.getX()) * cell);
            int rawY = mapCy + (int) ((wp.z + 0.5 - player.getZ()) * cell);
            int sx = MathHelper.clamp(rawX, x + 4, x + mapSize - 5);
            int sy = MathHelper.clamp(rawY, y + 4, y + mapSize - 5);
            boolean inside = sx == rawX && sy == rawY;
            int pin = wp.name.equals("GPS") ? 0xFF55CCFF : Draw.ACCENT_TEXT;

            ctx.fill(sx - 3, sy - 3, sx + 4, sy + 4, 0xFF000000);
            ctx.fill(sx - 2, sy - 2, sx + 3, sy + 3, inside ? pin : Draw.mix(pin, 0xFF000000, 0.35f));
            if (names.get() && inside) {
                String label = mc.textRenderer.trimToWidth(wp.name, 60);
                int lx = Math.min(sx + 6, x + mapSize - mc.textRenderer.getWidth(label) - 1);
                ctx.drawTextWithShadow(mc.textRenderer, label, lx, sy - 4, 0xFFFFFFFF);
            }
        }

        // стрелка игрока по направлению взгляда
        double rad = Math.toRadians(player.getYaw());
        double fx = -Math.sin(rad);
        double fz = Math.cos(rad);
        double px = -fz;
        double pz = fx;
        triangle(ctx, mapCx + fx * 6, mapCy + fz * 6,
                mapCx - fx * 3 + px * 4, mapCy - fz * 3 + pz * 4,
                mapCx - fx * 3 - px * 4, mapCy - fz * 3 - pz * 4, 0xFFFFFFFF);
        triangle(ctx, mapCx + fx * 4.5, mapCy + fz * 4.5,
                mapCx - fx * 2 + px * 2.5, mapCy - fz * 2 + pz * 2.5,
                mapCx - fx * 2 - px * 2.5, mapCy - fz * 2 - pz * 2.5, Draw.ACCENT);

        ctx.disableScissor();

        // стороны света
        ctx.drawTextWithShadow(mc.textRenderer, "N", mapCx - 2, y + 2, 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, "S", mapCx - 2, y + mapSize - 10, 0xFF9096A8);
        ctx.drawTextWithShadow(mc.textRenderer, "W", x + 3, mapCy - 4, 0xFF9096A8);
        ctx.drawTextWithShadow(mc.textRenderer, "E", x + mapSize - 8, mapCy - 4, 0xFF9096A8);

        // координаты под картой
        String coords = (int) player.getX() + " " + (int) player.getY() + " " + (int) player.getZ();
        ctx.drawTextWithShadow(mc.textRenderer, coords, mapCx - mc.textRenderer.getWidth(coords) / 2, y + mapSize + 3, 0xFFB0B6C8);

        // метки в мире (подпись с расстоянием над точкой)
        if (world.get()) {
            for (Waypoints.Waypoint wp : points) {
                Vec3d point = new Vec3d(wp.x + 0.5, wp.y + 1.0, wp.z + 0.5);
                int[] p = Projection.project(mc, point);
                if (p == null) continue;
                String text = wp.name + " " + (int) player.getEntityPos().distanceTo(point) + " м";
                int w = mc.textRenderer.getWidth(text) + 8;
                Draw.rounded(ctx, p[0] - w / 2, p[1] - 12, w, 12, 4, 0xB0101018);
                Draw.rounded(ctx, p[0] - w / 2, p[1], w, 1, 0, Draw.ACCENT);
                ctx.drawTextWithShadow(mc.textRenderer, text, p[0] - w / 2 + 4, p[1] - 10,
                        wp.name.equals("GPS") ? 0xFF55CCFF : Draw.ACCENT_TEXT);
            }
        }

        bx = x - 3;
        by = y - 3;
        bw = mapSize + 6;
        bh = mapSize + 20;
        hasBounds = true;
    }
}
