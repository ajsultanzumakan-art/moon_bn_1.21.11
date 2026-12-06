package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.util.math.MathHelper;

/** Частицы, которые постоянно летают в воздухе вокруг игрока. Видны только тебе. */
public class AirParticles extends Feature {
    private final NumberSetting type = number("type", "Вид (1 крит, 2 магия, 3 сердца, 4 огонь, 5 тотем, 6 звёзды)", 6, 1, HitParticles.TYPES.length, 1);
    private final NumberSetting amount = number("amount", "Количество за тик", 2, 1, 20, 1);
    private final NumberSetting radius = number("radius", "Радиус вокруг", 6.0, 1.0, 16.0, 0.5);
    private final NumberSetting height = number("height", "Высота над игроком", 3.0, 0.5, 8.0, 0.5);
    private final NumberSetting speed = number("speed", "Скорость полёта", 0.02, 0.0, 0.2, 0.01);

    public AirParticles() {
        super("airparticles", "Air Particles",
                "Вокруг тебя постоянно летают частицы (звёзды, сердечки, огонь и т.д.). "
                        + "Видны только тебе, на сервер ничего не отправляется.",
                Category.VISUAL);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        ParticleEffect effect = HitParticles.TYPES[MathHelper.clamp(type.getInt() - 1, 0, HitParticles.TYPES.length - 1)];
        double r = radius.get();
        double v = speed.get();

        for (int i = 0; i < amount.getInt(); i++) {
            double x = player.getX() + (mc.world.random.nextDouble() - 0.5) * 2.0 * r;
            double y = player.getY() - 0.5 + mc.world.random.nextDouble() * (height.get() + 0.5);
            double z = player.getZ() + (mc.world.random.nextDouble() - 0.5) * 2.0 * r;

            mc.world.addParticleClient(effect, x, y, z,
                    (mc.world.random.nextDouble() - 0.5) * v,
                    (mc.world.random.nextDouble() - 0.3) * v,
                    (mc.world.random.nextDouble() - 0.5) * v);
        }
    }
}
