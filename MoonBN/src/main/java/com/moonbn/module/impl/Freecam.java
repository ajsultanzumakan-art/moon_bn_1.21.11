package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Свободная камера: летаешь камерой отдельно от персонажа.
 * Клавиши движения, прыжок (вверх) и приседание (вниз) двигают камеру, а сам персонаж стоит на месте.
 */
public class Freecam extends Feature {
    private static boolean active;
    private static double px, py, pz, x, y, z;
    private static float yaw, pitch;

    private final NumberSetting speed = number("speed", "Скорость камеры", 0.6, 0.1, 3.0, 0.1);

    public Freecam() {
        super("freecam", "Free Camera",
                "Камера отделяется от персонажа и летает: WASD, прыжок вверх, приседание вниз. Персонаж стоит на месте.",
                Category.VISUAL);
    }

    public static boolean isActive() {
        return active;
    }

    public static double x(float delta) { return MathHelper.lerp(delta, px, x); }
    public static double y(float delta) { return MathHelper.lerp(delta, py, y); }
    public static double z(float delta) { return MathHelper.lerp(delta, pz, z); }
    public static float yaw() { return yaw; }
    public static float pitch() { return pitch; }

    public static void look(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90.0f, 90.0f);
    }

    public static boolean isMovementKey(KeyBinding key) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return key == mc.options.forwardKey || key == mc.options.backKey
                || key == mc.options.leftKey || key == mc.options.rightKey
                || key == mc.options.jumpKey || key == mc.options.sneakKey
                || key == mc.options.sprintKey;
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        Vec3d pos = mc.gameRenderer.getCamera().getCameraPos();
        x = px = pos.x;
        y = py = pos.y;
        z = pz = pos.z;
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        active = true;
    }

    @Override
    protected void onDisable() {
        active = false;
    }

    private static boolean down(MinecraftClient mc, KeyBinding key) {
        try {
            int code = InputUtil.fromTranslationKey(key.getBoundKeyTranslationKey()).getCode();
            return org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(), code) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            active = false;
            return;
        }
        if (!active) onEnable();

        px = x;
        py = y;
        pz = z;
        if (mc.currentScreen != null) return;

        double forward = (down(mc, mc.options.forwardKey) ? 1 : 0) - (down(mc, mc.options.backKey) ? 1 : 0);
        double side = (down(mc, mc.options.leftKey) ? 1 : 0) - (down(mc, mc.options.rightKey) ? 1 : 0);
        double up = (down(mc, mc.options.jumpKey) ? 1 : 0) - (down(mc, mc.options.sneakKey) ? 1 : 0);

        double rad = Math.toRadians(yaw);
        double dx = -Math.sin(rad) * forward + Math.cos(rad) * side;
        double dz = Math.cos(rad) * forward + Math.sin(rad) * side;
        double len = Math.sqrt(dx * dx + up * up + dz * dz);
        if (len < 1.0e-4) return;

        double s = speed.get() / Math.max(1.0, len);
        x += dx * s;
        y += up * s;
        z += dz * s;
    }
}
