package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.ParticlesMode;

/** Уменьшает количество частиц (до режима «Уменьшено»). */
public class LowParticles extends Feature {
    private ParticlesMode previous;

    public LowParticles() {
        super("lowparticles", "Low Particles",
                "Уменьшает количество частиц до режима «Уменьшено».",
                Category.OPT);
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null) return;
        GameOptions o = mc.options;
        previous = o.getParticles().getValue();
        o.getParticles().setValue(ParticlesMode.DECREASED);
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null || previous == null) return;
        mc.options.getParticles().setValue(previous);
        previous = null;
    }
}
