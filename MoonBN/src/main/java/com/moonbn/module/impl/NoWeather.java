package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

/** Убирает визуальные эффекты погоды (дождь, грозу). */
public class NoWeather extends Feature {
    public NoWeather() {
        super("noweather", "No Weather",
                "Убирает визуальные эффекты погоды: дождь и грозу.",
                Category.VISUAL);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientWorld world = mc.world;
        if (world == null) return;
        if (world.getRainGradient(1.0f) > 0.0f) world.setRainGradient(0.0f);
        if (world.getThunderGradient(1.0f) > 0.0f) world.setThunderGradient(0.0f);
    }
}
