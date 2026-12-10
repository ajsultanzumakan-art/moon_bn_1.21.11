package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

public class TargetHitParticles extends Feature {
    private final NumberSetting<Integer> count = new NumberSetting<>("count", 20, 1, 100, 1);
    private final NumberSetting<Float> size = new NumberSetting<>("size", 0.5f, 0.1f, 2f, 0.1f);
    private final BooleanSetting enabled = new BooleanSetting("enabled", true);

    public TargetHitParticles() {
        super("targethitparticles", "Target Hit Particles", Category.COMBAT);
        addSetting(count);
        addSetting(size);
        addSetting(enabled);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!enabled.get() || mc.player == null || mc.world == null) return;

        Entity target = mc.crosshairTarget != null ? mc.crosshairTarget.getEntityHit() : null;
        if (!(target instanceof LivingEntity)) return;

        spawnParticles(target);
    }

    private void spawnParticles(Entity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        int n = count.getInt();
        float s = size.getFloat();
        Vec3d center = target.getBoundingBox().getCenter();

        for (int i = 0; i < n; i++) {
            double ox = (Math.random() - 0.5) * target.getWidth();
            double oy = (Math.random() - 0.5) * target.getHeight();
            double oz = (Math.random() - 0.5) * target.getWidth();
            mc.world.addParticleClient(ParticleTypes.TOTEM_OF_UNDYING,
                    center.x + ox, center.y + oy, center.z + oz,
                    ox * 0.2, 0.1 + Math.abs(oy) * 0.1, oz * 0.2);
        }
    }
}
