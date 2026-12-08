package com.moonbn.module.impl;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

/**
 * Общие «человеческие» черты: случайные отклонения, плавный доворот с переменной скоростью,
 * случайная точка прицеливания в пределах тела цели и джиттер частоты. Используется боевыми
 * модулями, чтобы поведение выглядело менее машинным и предсказуемым.
 */
final class Humanizer {
    private static final Random RANDOM = new Random();

    private Humanizer() {}

    /** Случайная точка внутри хитбокса цели (не всегда центр). */
    static Vec3d aimPoint(LivingEntity target) {
        Box box = target.getBoundingBox();
        double x = box.minX + (box.maxX - box.minX) * (0.3 + 0.4 * RANDOM.nextDouble());
        double y = box.minY + (box.maxY - box.minY) * (0.25 + 0.5 * RANDOM.nextDouble());
        double z = box.minZ + (box.maxZ - box.minZ) * (0.3 + 0.4 * RANDOM.nextDouble());
        return new Vec3d(x, y, z);
    }

    /** Плавный шаг доворота: базовая скорость плюс случайное колебание (±30%). */
    static float rotStep(float base) {
        float jitter = base * (float) (0.15 + 0.3 * RANDOM.nextDouble());
        return base + jitter;
    }

    /** Джиттер частоты ударов в секунду: база плюс случайное отклонение в пределах jitter. */
    static double cpsJitter(double base, double jitter) {
        if (jitter <= 0) return base;
        return base + (RANDOM.nextDouble() * 2 - 1) * jitter;
    }

    /** Случайная задержка в тиках: base плюс случайное значение до jitter (включительно). */
    static int delayJitter(int base, int jitter) {
        if (jitter <= 0) return base;
        return base + RANDOM.nextInt(jitter + 1);
    }

    /** Нормализация угла к [-180, 180]. */
    static float wrapDegrees(float value) {
        return MathHelper.wrapDegrees(value);
    }
}
