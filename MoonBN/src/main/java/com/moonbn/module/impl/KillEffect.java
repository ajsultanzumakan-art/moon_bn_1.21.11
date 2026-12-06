package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Эффект убийства: когда цель, которую ты бил, умирает, на её месте вспыхивают частицы. Видно только тебе. */
public class KillEffect extends Feature {
    private static LivingEntity watched;
    private static long watchedAt;

    private final NumberSetting type = number("type", "Вид (1 крит, 2 магия, 3 сердца, 4 огонь, 5 тотем, 6 звёзды)", 5, 1, HitParticles.TYPES.length, 1);
    private final NumberSetting count = number("count", "Количество частиц", 40, 5, 150, 5);
    private final NumberSetting window = number("window", "Сколько секунд после удара смерть засчитывается", 3, 1, 10, 1);

    public KillEffect() {
        super("killeffect", "Kill Effect",
                "Если цель умерла в течение нескольких секунд после твоего удара, на её месте вспыхивают частицы "
                        + "выбранного вида. Видно только тебе.",
                Category.COMBAT);
    }

    public static void watch(LivingEntity target) {
        watched = target;
        watchedAt = System.currentTimeMillis();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        LivingEntity t = watched;
        if (t == null || mc.world == null) return;
        if (System.currentTimeMillis() - watchedAt > window.get() * 1000.0) {
            watched = null;
            return;
        }
        if (t.isAlive() && t.getHealth() > 0.0f && !t.isRemoved()) return;

        watched = null;
        ParticleEffect effect = HitParticles.TYPES[MathHelper.clamp(type.getInt() - 1, 0, HitParticles.TYPES.length - 1)];
        Vec3d c = t.getBoundingBox().getCenter();
        for (int i = 0; i < count.getInt(); i++) {
            double ox = (mc.world.random.nextDouble() - 0.5) * 1.2;
            double oy = (mc.world.random.nextDouble() - 0.5) * t.getHeight();
            double oz = (mc.world.random.nextDouble() - 0.5) * 1.2;
            mc.world.addParticleClient(effect, c.x + ox, c.y + oy, c.z + oz, ox * 0.3, 0.15 + Math.abs(oy) * 0.1, oz * 0.3);
        }
    }
}
