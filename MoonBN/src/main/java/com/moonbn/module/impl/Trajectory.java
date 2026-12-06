package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.Projection;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Траектория: показывает, куда упадёт жемчуг, снежок, зелье, стрела или трезубец. Считается раз в тик. */
public class Trajectory extends Feature {
    private final NumberSetting steps = number("steps", "Длина расчёта (шаги)", 100, 20, 200, 10);
    private final BooleanSetting landing = bool("landing", "Отмечать точку падения", true);
    private final BooleanSetting distance = bool("distance", "Подписывать расстояние до точки", true);
    private final BooleanSetting bow = bool("bow", "Учитывать натяжение лука", true);

    private final List<Vec3d> path = new ArrayList<>();
    private Vec3d end;

    public Trajectory() {
        super("trajectory", "Trajectory",
                "Рисует путь брошенного предмета: эндер-жемчуг, снежок, яйцо, зелье, пузырёк опыта, стрела "
                        + "из лука или арбалета, трезубец. Для лука нужно натягивать тетиву. Считается один раз за тик.",
                Category.VISUAL);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        path.clear();
        end = null;
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.currentScreen != null) return;

        ItemStack stack = player.getMainHandStack();
        double speed;
        double gravity;
        double roll = 0.0;

        if (stack.isOf(Items.BOW) || (player.isUsingItem() && player.getActiveItem().isOf(Items.BOW))) {
            if (!player.isUsingItem()) return;
            float pull = BowItem.getPullProgress(player.getItemUseTime());
            if (pull < 0.1f) return;
            speed = bow.get() ? pull * 3.0 : 3.0;
            gravity = 0.05;
        } else if (stack.isOf(Items.CROSSBOW)) {
            if (!CrossbowItem.isCharged(stack)) return;
            speed = 3.15;
            gravity = 0.05;
        } else if (stack.isOf(Items.TRIDENT)) {
            speed = 2.5;
            gravity = 0.05;
        } else if (stack.isOf(Items.ENDER_PEARL) || stack.isOf(Items.SNOWBALL) || stack.isOf(Items.EGG)) {
            speed = 1.5;
            gravity = 0.03;
        } else if (stack.isOf(Items.EXPERIENCE_BOTTLE)) {
            speed = 0.7;
            gravity = 0.07;
            roll = -20.0;
        } else if (stack.isOf(Items.SPLASH_POTION) || stack.isOf(Items.LINGERING_POTION)) {
            speed = 0.5;
            gravity = 0.05;
            roll = -20.0;
        } else {
            return;
        }

        double yaw = Math.toRadians(player.getYaw());
        double pitch = Math.toRadians(player.getPitch());
        double rollPitch = Math.toRadians(player.getPitch() + roll);
        Vec3d dir = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(rollPitch), Math.cos(yaw) * Math.cos(pitch)).normalize();

        Vec3d own = player.getVelocity();
        Vec3d vel = dir.multiply(speed).add(own.x, player.isOnGround() ? 0.0 : own.y, own.z);
        Vec3d pos = new Vec3d(player.getX(), player.getEyeY() - 0.1, player.getZ());
        path.add(pos);

        for (int i = 0; i < steps.getInt(); i++) {
            Vec3d next = pos.add(vel);
            var hit = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) {
                path.add(hit.getPos());
                end = hit.getPos();
                return;
            }
            path.add(next);
            pos = next;
            vel = vel.multiply(0.99).add(0.0, -gravity, 0.0);
            if (pos.y < mc.world.getBottomY() - 32) return;
        }
    }

    @Override
    public void onHud(DrawContext ctx) {
        if (path.size() < 2) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        int[] prev = null;
        for (Vec3d point : new ArrayList<>(path)) {
            int[] p = Projection.project(mc, point);
            if (p != null && prev != null) Draw.line(ctx, prev[0], prev[1], p[0], p[1], Draw.ACCENT_TEXT);
            prev = p;
        }

        if (end != null && landing.get()) {
            int[] p = Projection.project(mc, end);
            if (p != null) {
                ctx.fill(p[0] - 3, p[1] - 3, p[0] + 4, p[1] + 4, 0xFFFFFFFF);
                ctx.fill(p[0] - 2, p[1] - 2, p[0] + 3, p[1] + 3, 0xFFFF5566);
                if (distance.get()) {
                    String text = String.format(Locale.ROOT, "%.1f м", mc.player.getEyePos().distanceTo(end));
                    ctx.drawCenteredTextWithShadow(mc.textRenderer, text, p[0], p[1] + 7, 0xFFFFFFFF);
                }
            }
        }
    }
}
