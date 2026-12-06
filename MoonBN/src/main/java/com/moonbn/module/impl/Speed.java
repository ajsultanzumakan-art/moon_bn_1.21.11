package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Скорость: ускоряет бег по земле и в воздухе, по желанию сам прыгает. */
public class Speed extends Feature {
    private final NumberSetting speed = number("speed", "Скорость (блоков за тик)", 0.35, 0.1, 1.0, 0.05);
    private final BooleanSetting autoJump = bool("jump", "Авто-прыжок на земле", true);
    private final BooleanSetting inAir = bool("air", "Ускорять и в воздухе", true);

    private boolean forcedJump;

    public Speed() {
        super("speed", "Speed",
                "Ускоряет движение. Скорость задаётся в блоках за тик: обычный бег около 0,22, спринт около 0,28. "
                        + "Работает там, где это разрешено.",
                Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        forcedJump = false;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) return;

        if (forcedJump && !player.isOnGround()) {
            mc.options.jumpKey.setPressed(false);
            forcedJump = false;
        }
        if (player.isTouchingWater() || player.isSneaking() || player.isClimbing() || player.hasVehicle()) return;
        if (Util.isGliding(player)) return;

        float forward = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
        float side = (mc.options.leftKey.isPressed() ? 1 : 0) - (mc.options.rightKey.isPressed() ? 1 : 0);
        if (forward == 0 && side == 0) return;

        if (autoJump.get() && player.isOnGround()) {
            mc.options.jumpKey.setPressed(true);
            forcedJump = true;
        }
        if (!player.isOnGround() && !inAir.get()) return;

        double yaw = Math.toRadians(player.getYaw());
        double x = -Math.sin(yaw) * forward + Math.cos(yaw) * side;
        double z = Math.cos(yaw) * forward + Math.sin(yaw) * side;
        double length = Math.sqrt(x * x + z * z);
        if (length < 1.0E-4) return;

        Vec3d v = player.getVelocity();
        player.setVelocity(x / length * speed.get(), v.y, z / length * speed.get());
    }
}
