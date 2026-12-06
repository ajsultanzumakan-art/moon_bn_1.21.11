package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Паук: лазание по стенам, пока идёшь на стену. */
public class Spider extends Feature {
    private final NumberSetting speed = number("speed", "Скорость подъёма", 0.25, 0.1, 0.8, 0.05);
    private final BooleanSetting onlyForward = bool("forward", "Только при зажатой клавише вперёд", true);

    public Spider() {
        super("spider", "Spider",
                "Лазание по стенам: иди на стену и поднимайся вверх. Работает на серверах, где это разрешено.",
                Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) return;
        if (!player.horizontalCollision || player.isSneaking()) return;
        if (onlyForward.get() && !mc.options.forwardKey.isPressed()) return;

        Vec3d v = player.getVelocity();
        player.setVelocity(v.x, speed.get(), v.z);
    }
}
