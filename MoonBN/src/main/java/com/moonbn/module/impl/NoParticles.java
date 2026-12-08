package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.ParticlesMode;

/** Полностью отключает частицы. */
public class NoParticles extends Feature {
    private ParticlesMode previous;

    public NoParticles() {
        super("noparticles", "No Particles",
                "Полностью отключает частицы в игре.",
                Category.OPT);
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null) return;
        GameOptions o = mc.options;
        previous = o.getParticles().getValue();
        o.getParticles().setValue(ParticlesMode.MINIMAL);
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null || previous == null) return;
        mc.options.getParticles().setValue(previous);
        previous = null;
    }
}
