package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Партиклы при ударе: чисто визуальные эффекты на твоём экране, сервер о них не знает. */
public class HitParticles extends Feature {
    static final ParticleEffect[] TYPES = {
            ParticleTypes.CRIT,
            ParticleTypes.ENCHANTED_HIT,
            ParticleTypes.HEART,
            ParticleTypes.FLAME,
            ParticleTypes.TOTEM_OF_UNDYING,
            ParticleTypes.END_ROD
    };
    private static final String[] NAMES = {"крит", "магический крит", "сердечки", "огонь", "тотем", "звёзды"};

    private final NumberSetting type = number("type", "Вид (1 крит, 2 магия, 3 сердца, 4 огонь, 5 тотем, 6 звёзды)", 1, 1, TYPES.length, 1);
    private final NumberSetting count = number("count", "Количество за удар", 12, 1, 60, 1);
    private final NumberSetting spread = number("spread", "Разброс", 0.5, 0.1, 2.0, 0.1);

    public HitParticles() {
        super("hitparticles", "Hit Particles",
                "Красивые частицы вокруг цели при каждом ударе (руками, КиллАурой или ТриггерБотом). "
                        + "Видны только тебе. Вид выбирается числом 1–" + TYPES.length + ".",
                Category.VISUAL);
    }

    /** Вызывается из MoonBn при каждом ударе игрока. */
    public static void onAttack(LivingEntity target) {
        Feature feature = FeatureManager.get("hitparticles");
        if (feature instanceof HitParticles self && self.isEnabled()) self.spawn(target);
    }

    private void spawn(LivingEntity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;

        ParticleEffect effect = TYPES[MathHelper.clamp(type.getInt() - 1, 0, TYPES.length - 1)];
        Vec3d center = target.getBoundingBox().getCenter();
        double width = target.getWidth() * spread.get();
        double height = target.getHeight() * 0.5 * spread.get();

        for (int i = 0; i < count.getInt(); i++) {
            double ox = (mc.world.random.nextDouble() - 0.5) * 2.0 * width;
            double oy = (mc.world.random.nextDouble() - 0.5) * 2.0 * height;
            double oz = (mc.world.random.nextDouble() - 0.5) * 2.0 * width;
            mc.world.addParticleClient(effect,
                    center.x + ox, center.y + oy, center.z + oz,
                    ox * 0.2, 0.1 + Math.abs(oy) * 0.1, oz * 0.2);
        }
    }

    public static String nameOf(int index) {
        return NAMES[MathHelper.clamp(index - 1, 0, NAMES.length - 1)];
    }
}
