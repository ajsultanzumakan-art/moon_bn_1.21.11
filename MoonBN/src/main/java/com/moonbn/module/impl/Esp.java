package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.gui.Projection;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ESP: рамки через стены вокруг игроков, мобов, предметов и блоков (сундуки, шалкеры и т.д.).
 * Рисуется только на твоём экране.
 */
public class Esp extends Feature {
    private final BooleanSetting players = bool("players", "Игроки", true);
    private final BooleanSetting hostile = bool("hostile", "Враждебные мобы", false);
    private final BooleanSetting passive = bool("passive", "Мирные мобы", false);
    private final BooleanSetting items = bool("items", "Выброшенные предметы", false);
    private final BooleanSetting chests = bool("chests", "Сундуки", true);
    private final BooleanSetting ender = bool("ender", "Эндер-сундуки", true);
    private final BooleanSetting shulkers = bool("shulkers", "Шалкеры", true);
    private final BooleanSetting barrels = bool("barrels", "Бочки", false);
    private final BooleanSetting spawners = bool("spawners", "Спавнеры", false);
    private final BooleanSetting hoppers = bool("hoppers", "Воронки", false);
    private final NumberSetting range = number("range", "Дальность (блоки)", 64, 8, 160, 4);
    private final BooleanSetting fill = bool("fill", "Полупрозрачная заливка", true);
    private final BooleanSetting labels = bool("labels", "Подписи (название, ХП, расстояние)", true);
    private final BooleanSetting glow = bool("glow", "Ещё и свечение игроков (контур)", false);
    private final NumberSetting opacity = number("opacity", "Outline Opacity (%)", 100, 20, 100, 5);
    private final NumberSetting thickness = number("thickness", "Outline Thickness (px)", 1, 1, 4, 1);
    private final NumberSetting hueEnemy = number("hueenemy", "Enemy Color (hue)", 350, 0, 360, 5);
    private final NumberSetting hueFriend = number("huefriend", "Friend Color (hue)", 135, 0, 360, 5);
    private final NumberSetting hueTeam = number("hueteam", "Teammate Color (hue)", 200, 0, 360, 5);
    private final NumberSetting hueHostile = number("huehostile", "Hostile Mob Color (hue)", 35, 0, 360, 5);
    private final NumberSetting huePassive = number("huepassive", "Passive Mob Color (hue)", 100, 0, 360, 5);
    private final NumberSetting hueItem = number("hueitem", "Item Color (hue)", 195, 0, 360, 5);
    private final NumberSetting fovFix = number("fovfix", "Поправка угла обзора (градусы)", 0, -30, 30, 1);

    private record Found(Box box, int color, String label) {}

    private final List<Found> blocks = new ArrayList<>();
    private int ticks;

    public Esp() {
        super("esp", "ESP",
                "Рамки через стены вокруг игроков, мобов, предметов, сундуков, шалкеров, спавнеров и др. "
                        + "Если при беге или смене угла обзора рамки смещаются, подправь «Поправку угла обзора».",
                Category.VISUAL);
    }

    // ---------- сбор блоков ----------

    @Override
    public void onTick(MinecraftClient mc) {
        Projection.fovCorrection = fovFix.get();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        if (glow.get()) {
            for (Entity entity : mc.world.getEntities()) {
                if (entity instanceof PlayerEntity && entity != player && !entity.isGlowing()) entity.setGlowing(true);
            }
        }

        if (++ticks >= 10) {
            ticks = 0;
            scanBlocks(mc, player);
        }
    }

    private void scanBlocks(MinecraftClient mc, ClientPlayerEntity player) {
        blocks.clear();
        boolean any = chests.get() || ender.get() || shulkers.get() || barrels.get() || spawners.get() || hoppers.get();
        if (!any) return;

        int chunkRange = (int) Math.ceil(range.get() * FpsBoost.rangeScale() / 16.0);
        ChunkPos center = player.getChunkPos();
        Vec3d eye = player.getEyePos();

        for (int cx = center.x - chunkRange; cx <= center.x + chunkRange; cx++) {
            for (int cz = center.z - chunkRange; cz <= center.z + chunkRange; cz++) {
                WorldChunk chunk = mc.world.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int color;
                    String name;
                    if (be instanceof EnderChestBlockEntity) {
                        if (!ender.get()) continue;
                        color = 0xFFB44CFF;
                        name = "Эндер-сундук";
                    } else if (be instanceof ChestBlockEntity) {
                        if (!chests.get()) continue;
                        color = 0xFFFFA42E;
                        name = "Сундук";
                    } else if (be instanceof ShulkerBoxBlockEntity) {
                        if (!shulkers.get()) continue;
                        color = 0xFFFF6EC7;
                        name = "Шалкер";
                    } else if (be instanceof BarrelBlockEntity) {
                        if (!barrels.get()) continue;
                        color = 0xFFC08040;
                        name = "Бочка";
                    } else if (be instanceof MobSpawnerBlockEntity) {
                        if (!spawners.get()) continue;
                        color = 0xFFFF4444;
                        name = "Спавнер";
                    } else if (be instanceof HopperBlockEntity) {
                        if (!hoppers.get()) continue;
                        color = 0xFF9AA0B0;
                        name = "Воронка";
                    } else {
                        continue;
                    }

                    BlockPos pos = be.getPos();
                    if (eye.distanceTo(Vec3d.ofCenter(pos)) > range.get() * FpsBoost.rangeScale()) continue;

                    VoxelShape shape = mc.world.getBlockState(pos).getOutlineShape(mc.world, pos);
                    Box box = shape.isEmpty() ? new Box(pos) : shape.getBoundingBox().offset(pos);
                    blocks.add(new Found(box, color, name));
                }
            }
        }
    }

    // ---------- отрисовка ----------

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;
        Vec3d eye = player.getEyePos();

        for (Found b : blocks) {
            String label = labels.get()
                    ? b.label + " " + (int) eye.distanceTo(b.box.getCenter()) + " м"
                    : null;
            drawBox(ctx, mc, b.box, b.color, label);
        }

        for (Entity entity : mc.world.getEntities()) {
            if (entity == player) continue;
            if (eye.distanceTo(entity.getEntityPos()) > range.get() * FpsBoost.rangeScale()) continue;

            int color;
            String label = null;
            if (entity instanceof PlayerEntity other) {
                if (!players.get() || other.isSpectator() || !other.isAlive()) continue;
                String name = other.getName().getString();
                if (FriendManager.isFriend(name)) color = hue(hueFriend.get());
                else if (Teams.protects(player, other)) color = hue(hueTeam.get());
                else color = hue(hueEnemy.get());
                if (labels.get()) {
                    label = name + " " + String.format(Locale.ROOT, "%.1f", other.getHealth() + other.getAbsorptionAmount())
                            + " ХП " + (int) player.distanceTo(other) + " м";
                }
            } else if (entity instanceof LivingEntity living) {
                boolean isHostile = living instanceof Monster;
                if (isHostile ? !hostile.get() : !passive.get()) continue;
                if (!living.isAlive()) continue;
                color = hue(isHostile ? hueHostile.get() : huePassive.get());
                if (labels.get()) label = living.getName().getString() + " " + (int) player.distanceTo(living) + " м";
            } else if (entity instanceof ItemEntity item) {
                if (!items.get()) continue;
                color = hue(hueItem.get());
                if (labels.get()) {
                    label = item.getStack().getName().getString() + " x" + item.getStack().getCount();
                }
            } else {
                continue;
            }
            drawBox(ctx, mc, com.moonbn.gui.WorldDraw.box(entity), color, label);
        }
    }

    private static int hue(double degrees) {
        return com.moonbn.gui.Lines.hsv((float) (degrees / 360.0), 0.7f, 1.0f, 255);
    }

    private void drawBox(DrawContext ctx, MinecraftClient mc, Box box, int color, String label) {
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;

        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    int[] p = Projection.project(mc, new Vec3d(x, y, z));
                    if (p == null) return; // часть рамки позади камеры
                    minX = Math.min(minX, p[0]);
                    minY = Math.min(minY, p[1]);
                    maxX = Math.max(maxX, p[0]);
                    maxY = Math.max(maxY, p[1]);
                }
            }
        }

        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();
        if (maxX < 0 || minX > screenW || maxY < 0 || minY > screenH) return;
        if (maxX - minX > screenW * 3 || maxY - minY > screenH * 3) return;

        int rgb = color & 0xFFFFFF;
        int a = Math.max(20, Math.min(255, (int) (opacity.get() * 255 / 100)));
        int line = (a << 24) | rgb;
        int t = thickness.getInt();
        if (fill.get()) ctx.fill(minX, minY, maxX, maxY, ((0x28 * a / 255) << 24) | rgb);
        ctx.fill(minX, minY, maxX, minY + t, line);
        ctx.fill(minX, maxY - t, maxX, maxY, line);
        ctx.fill(minX, minY, minX + t, maxY, line);
        ctx.fill(maxX - t, minY, maxX, maxY, line);

        if (label != null) {
            int w = mc.textRenderer.getWidth(label);
            ctx.drawTextWithShadow(mc.textRenderer, label, (minX + maxX) / 2 - w / 2, minY - 10, color);
        }
    }

    @Override
    protected void onDisable() {
        blocks.clear();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        for (Entity entity : mc.world.getEntities()) {
            if (entity instanceof PlayerEntity && entity != mc.player && entity.isGlowing()) entity.setGlowing(false);
        }
    }
}
