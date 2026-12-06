package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Полёт: пробел вверх, Shift вниз, без клавиш висишь на месте. */
public class Fly extends Feature {
    private final NumberSetting speed = number("speed", "Скорость по горизонтали", 0.6, 0.1, 3.0, 0.05);
    private final NumberSetting vertical = number("vertical", "Скорость вверх и вниз", 0.4, 0.1, 2.0, 0.05);

    public Fly() {
        super("fly", "Fly",
                "Свободный полёт: пробел вверх, Shift вниз, без клавиш ты зависаешь. Работает там, где это разрешено. "
                        + "Выключай над землёй: падение даёт обычный урон.",
                Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) return;
        if (player.hasVehicle() || Util.isGliding(player)) return;

        float forward = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
        float side = (mc.options.leftKey.isPressed() ? 1 : 0) - (mc.options.rightKey.isPressed() ? 1 : 0);

        double vx = 0, vz = 0;
        if (forward != 0 || side != 0) {
            double yaw = Math.toRadians(player.getYaw());
            double x = -Math.sin(yaw) * forward + Math.cos(yaw) * side;
            double z = Math.cos(yaw) * forward + Math.sin(yaw) * side;
            double length = Math.sqrt(x * x + z * z);
            if (length > 1.0E-4) {
                vx = x / length * speed.get();
                vz = z / length * speed.get();
            }
        }

        double vy = 0;
        if (mc.options.jumpKey.isPressed()) vy += vertical.get();
        if (mc.options.sneakKey.isPressed()) vy -= vertical.get();

        player.setVelocity(vx, vy, vz);
    }
}
