package com.moonbn.module.impl;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Вспомогательный класс для плавных движений (Yaw/Pitch),
 * имитирующий поведение игрока в Minecraft.
 */
public class Humanizer {
    /**
     * Вычисляет точку в мире, куда смотрит игрок, исходя из его текущих углов обзора.
     * @param targetEntity Целевая сущность.
     * @return Вектор позиции цели.
     */
    public static Vec3d aimPoint(LivingEntity targetEntity) {
        return new Vec3d(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ());
    }

    /**
     * Определяет оптимальный шаг поворота для плавности.
     * @param maxStep Максимальный шаг (например, 15.0).
     * @return Вычисленный шаг.
     */
    public static float rotStep(float maxStep) {
        return Math.max(0.5f, maxStep);
    }

    /**
     * Вычисляет разброс CPS (±).
     * @param base Базовый CPS.
     * @param jitter Разброс.
     * @return Случайное значение CPS в диапазоне [base - jitter, base + jitter].
     */
    public static double cpsJitter(double base, double jitter) {
        double v = base + (Math.random() * 2.0 - 1.0) * jitter;
        return Math.max(0.5, v);
    }
}