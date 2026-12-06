package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Анти-АФК: через заданное время бездействия сам прыгает и немного поворачивает голову. */
public class AntiAfk extends Feature {
    private final NumberSetting interval = number("interval", "Интервал между действиями (секунды)", 30, 5, 300, 5);
    private final NumberSetting mode = number("mode", "Действие: 1 прыжок, 2 поворот головы, 3 и то и другое", 3, 1, 3, 1);
    private final NumberSetting angle = number("angle", "Угол поворота (градусы)", 10, 2, 45, 1);
    private final BooleanSetting onlyIdle = bool("idle", "Только если ты ничего не нажимаешь", true);

    private int ticks;
    private int releaseJump;
    private boolean flip;

    public AntiAfk() {
        super("antiafk", "Anti AFK",
                "Если ты долго ничего не нажимаешь, сам прыгает и слегка поворачивает голову, чтобы тебя не выкинуло "
                        + "за бездействие. Интервал и действие настраиваются.",
                Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        ticks = 0;
        releaseJump = 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null) return;

        if (releaseJump > 0 && --releaseJump == 0) mc.options.jumpKey.setPressed(false);

        boolean busy = mc.currentScreen != null || mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed()
                || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed() || mc.options.attackKey.isPressed()
                || mc.options.useKey.isPressed() || mc.options.jumpKey.isPressed();
        if (busy && onlyIdle.get()) {
            ticks = 0;
            return;
        }

        if (++ticks < interval.getInt() * 20) return;
        ticks = 0;

        int m = mode.getInt();
        if ((m == 1 || m == 3) && player.isOnGround()) {
            mc.options.jumpKey.setPressed(true);
            releaseJump = 2;
        }
        if (m == 2 || m == 3) {
            player.setYaw(player.getYaw() + (flip ? 1 : -1) * (float) angle.get());
            flip = !flip;
        }
    }
}
