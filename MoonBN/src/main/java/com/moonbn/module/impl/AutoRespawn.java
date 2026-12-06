package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;

/** АвтоВозрождение: после смерти сам нажимает «Возродиться». */
public class AutoRespawn extends Feature {
    private final NumberSetting delay = number("delay", "Пауза перед возрождением (тики)", 10, 0, 100, 1);
    private int ticks;

    public AutoRespawn() {
        super("autorespawn", "Auto Respawn",
                "После смерти сам нажимает «Возродиться», пауза настраивается.",
                Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;
        if (!(mc.currentScreen instanceof DeathScreen)) {
            ticks = 0;
            return;
        }
        if (++ticks >= delay.getInt()) {
            mc.player.requestRespawn();
            ticks = 0;
        }
    }
}
