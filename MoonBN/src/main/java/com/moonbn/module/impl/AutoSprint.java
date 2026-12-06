package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Авто-спринт: бежишь вперёд, не нажимая Ctrl. */
public class AutoSprint extends Feature {
    public AutoSprint() {
        super("autosprint", "Auto Sprint",
                "Включает спринт, пока ты идёшь вперёд.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) return;
        if (!mc.options.forwardKey.isPressed() || player.isSneaking() || player.horizontalCollision) return;
        if (player.getHungerManager().getFoodLevel() <= 6) return;
        player.setSprinting(true);
    }
}
