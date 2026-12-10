package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

/** Визуальные частицы вокруг цели под прицелом. */
public class TargetHitParticles extends Feature {
    private final NumberSetting count = number("count", "Количество частиц", 20, 1, 100, 1);
    private final NumberSetting size = number("size", "Размер разброса", 0.5, 0.1, 2.0, 0.1);
    private final BooleanSetting enabled = bool("enabled", "Включено", true);

    public TargetHitParticles() {
        super("targethitparticles", "Target Hit Particles",
                "Рисует частицы вокруг цели под прицелом (только визуально, сервер не знает).",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!enabled.get() || mc.player == null || mc.world == null) return;

        Entity target = null;
        if (mc.crosshairTarget instanceof EntityHitResult ehr) {
            target = ehr.getEntity();
        }
        if (!(target instanceof LivingEntity)) return;

        spawnParticles((LivingEntity) target);
    }

    private void spawnParticles(LivingEntity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        int n = count.getInt();
        float s = (float) size.get();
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
