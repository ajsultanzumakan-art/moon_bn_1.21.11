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
     * @return Вектор позиции цели относительно игрока.
     */
    public static Vec3d aimPoint(LivingEntity targetEntity) {
        // Используем позицию цели как точку прицеливания
        return targetEntity.getPos();
    }

    /**
     * Определяет оптимальный шаг поворота для плавности.
     * @param maxStep Максимальный шаг (например, 15.0).
     * @return Вычисленный шаг.
     */
    public static float rotStep(float maxStep) {
        return Math.max(0.5f, maxStep);
    }
}