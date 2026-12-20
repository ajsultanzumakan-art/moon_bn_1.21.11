package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.StringSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Silent Aim.
 * <p>
 * Режимы (настройка "Mode"):
 * <ul>
 *   <li><b>auto</b> — F1: удар перенаправляется без изменения углов камеры; F5: игрок плавно
 *       поворачивается к цели.</li>
 *   <li><b>silent</b> — всегда перенаправлять удар без поворота камеры (как F1).</li>
 *   <li><b>rotate</b> — всегда поворачивать игрока к цели (как F5).</li>
 * </ul>
 * Приоритет целей: наименьшее HP → ближайшее расстояние. Для стабильности применяется гистерезис:
 * переключение происходит только если новая цель заметно лучше (меньше HP или заметно ближе).
 * Учитывается предсказание движения цели (velocity prediction), чтобы попадать по движущимся игрокам.
 */
public class SilentAim extends Feature {
    private final BooleanSetting enabled = bool("enabled", "Silent Aim", false);
    private final StringSetting mode = str("mode", "Mode", "auto");
    private final BooleanSetting autoAttack = bool("autoattack", "Auto Attack", true);
    private final NumberSetting range = number("range", "Range", 6.0, 1.0, 20.0, 0.1);
    private final NumberSetting fov = number("fov", "FOV", 360.0, 0.0, 360.0, 1.0);
    private final NumberSetting prediction = number("prediction", "Prediction", 0.5, 0.0, 1.0, 0.05);
    private final BooleanSetting players = bool("players", "Players", true);
    private final BooleanSetting friends = bool("friends", "Friends", false);
    private final BooleanSetting allies = bool("allies", "Allies", false);
    private final BooleanSetting hostile = bool("hostile", "Hostile", true);
    private final BooleanSetting passive = bool("passive", "Passive", false);
    private final BooleanSetting stands = bool("stands", "Armor Stands", false);
    private final BooleanSetting walls = bool("walls", "Through Walls", false);

    private LivingEntity target;
    private Vec3d targetPosition;
    private int lastAttackTick = -1;

    public SilentAim() {
        super("silentaim", "Silent Aim",
                "Перенаправляет удар на выбранную цель. Режим: auto (F1 без поворота камеры / F5 с поворотом), "
                        + "silent (всегда без поворота), rotate (всегда с поворотом). Приоритет: наименьшее HP → ближайшее расстояние.",
                Category.COMBAT);
    }

    @Override
    public void onEnable() {
        target = null;
        targetPosition = null;
        lastAttackTick = -1;
    }

    @Override
    public void onDisable() {
        target = null;
        targetPosition = null;
        lastAttackTick = -1;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!enabled.get() || mc == null || mc.player == null || mc.world == null) {
            target = null;
            targetPosition = null;
            return;
        }
        findTarget(mc);
        if (autoAttack.get() && target != null) {
            tryAutoAttack(mc);
        }
    }

    /** Общая система выбора цели. Приоритет: наименьшее HP → ближайшее расстояние. С гистерезисом. */
    public void findTarget(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;

        LivingEntity bestTarget = null;
        double bestHealth = Double.MAX_VALUE;
        double bestDist = Double.MAX_VALUE;
        double maxDistSq = range.get() * range.get();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living == mc.player) continue;
            if (!living.isAlive()) continue;

            // Фильтры по типу цели
            if (living instanceof PlayerEntity && !players.get()) continue;
            if (living instanceof ArmorStandEntity && !stands.get()) continue;
            if (living instanceof Monster && !hostile.get()) continue;
            if (!(living instanceof Monster) && !(living instanceof PlayerEntity) && !passive.get()) continue;

            // Проверка друзей/союзников/ботов
            if (living instanceof PlayerEntity player) {
                if (com.moonbn.module.impl.Friends.protects(player)) continue;
                if (com.moonbn.module.impl.Teams.protects(mc.player, player)) continue;
                if (com.moonbn.module.impl.AntiBot.isBot(player)) continue;
            }

            double distSq = mc.player.squaredDistanceTo(living);
            if (distSq > maxDistSq) continue;

            // FOV проверка
            Vec3d lookVec = mc.player.getRotationVec(1.0f);
            Vec3d toTarget = new Vec3d(living.getX(), living.getY(), living.getZ())
                    .subtract(new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ())).normalize();
            double dot = lookVec.dotProduct(toTarget);
            double fovCos = Math.cos(Math.toRadians(fov.get() / 2.0));
            if (dot < fovCos) continue;

            // Стены
            if (!walls.get() && !mc.player.canSee(living)) continue;

            double health = living.getHealth() + living.getAbsorptionAmount();

            // Приоритет: меньше HP → лучше. При равенстве HP: ближе → лучше.
            boolean better = false;
            if (health < bestHealth - 0.01) {
                better = true;
            } else if (Math.abs(health - bestHealth) <= 0.01 && distSq < bestDist) {
                better = true;
            }

            if (better) {
                bestTarget = living;
                bestHealth = health;
                bestDist = distSq;
            }
        }

        // Проверка актуальности текущей цели
        if (target != null) {
            if (!target.isAlive() ||
                    mc.player.squaredDistanceTo(target) > maxDistSq ||
                    (target instanceof PlayerEntity player && (com.moonbn.module.impl.Friends.protects(player) ||
                            com.moonbn.module.impl.Teams.protects(mc.player, player) ||
                            com.moonbn.module.impl.AntiBot.isBot(player))) ||
                    (!walls.get() && !mc.player.canSee(target))) {
                target = null;
                targetPosition = null;
            }
        }

        // Гистерезис: переключаемся только если новой цели нет, либо новая заметно лучше.
        if (target == null) {
            target = bestTarget;
            targetPosition = (target != null) ? predictedPos(target) : null;
        } else if (bestTarget != null && bestTarget != target) {
            double curHealth = target.getHealth() + target.getAbsorptionAmount();
            double newHealth = bestTarget.getHealth() + bestTarget.getAbsorptionAmount();
            // Переключаемся, если новая цель имеет хотя бы на 10% меньше HP, либо при равном HP заметно ближе (на 30%).
            if (newHealth < curHealth * 0.9
                    || (Math.abs(newHealth - curHealth) <= 0.01
                    && mc.player.squaredDistanceTo(bestTarget) < mc.player.squaredDistanceTo(target) * 0.7)) {
                target = bestTarget;
                targetPosition = predictedPos(target);
            }
        }
    }

    /** Точка с учётом предсказания движения цели. */
    private Vec3d predictedPos(LivingEntity entity) {
        Vec3d pos = new Vec3d(entity.getX(), entity.getY(), entity.getZ());
        double p = prediction.get();
        if (p > 0.0) {
            Vec3d vel = entity.getVelocity();
            pos = pos.add(vel.x * p * 2.0, vel.y * p * 2.0, vel.z * p * 2.0);
        }
        return pos;
    }

    public LivingEntity getTarget() {
        return target;
    }

    public Vec3d getTargetPosition() {
        return targetPosition;
    }

    public boolean isEnabled() {
        return enabled.get();
    }

    /** Нужно ли поворачивать игрока к цели (F5-поведение). Используется миксином. */
    public boolean shouldRotate(MinecraftClient mc) {
        String m = mode.get();
        if ("rotate".equalsIgnoreCase(m)) return true;
        if ("silent".equalsIgnoreCase(m)) return false;
        // auto: ориентируемся по перспективе
        return mc.options != null && !mc.options.getPerspective().isFirstPerson();
    }

    /**
     * F1-режим: перенаправление удара без изменения углов камеры.
     * Возвращает true, если удар был перенаправлен на цель.
     */
    public boolean aimThroughSilentAim(MinecraftClient mc) {
        if (!enabled.get() || target == null || mc.player == null || mc.interactionManager == null) return false;
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    /**
     * F5-режим: реальный поворот игрока к цели (yaw/pitch) без изменения камеры.
     */
    public boolean rotateToTarget(MinecraftClient mc) {
        if (!enabled.get() || target == null || mc.player == null) return false;

        Vec3d predicted = predictedPos(target);
        Vec3d eye = mc.player.getEyePos();
        double dx = predicted.x - eye.x;
        double dy = predicted.y - eye.y;
        double dz = predicted.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

        // Плавный поворот без скачков
        float dyaw = MathHelper.wrapDegrees(targetYaw - mc.player.getYaw());
        float dpitch = MathHelper.wrapDegrees(targetPitch - mc.player.getPitch());
        float maxStep = Math.max(0.5f, Humanizer.rotStep(15.0f));
        dyaw = MathHelper.clamp(dyaw, -maxStep, maxStep);
        dpitch = MathHelper.clamp(dpitch, -maxStep, maxStep);

        mc.player.setYaw(mc.player.getYaw() + dyaw);
        mc.player.setPitch(mc.player.getPitch() + dpitch);
        return true;
    }

    /** Автоматическая атака по цели с учётом кулдауна. */
    private void tryAutoAttack(MinecraftClient mc) {
        if (target == null || mc.player == null || mc.interactionManager == null) return;
        int currentTick = mc.player.age;
        if (currentTick - lastAttackTick < 1) return; // минимум 1 тик между атаками
        if (!Combat.allow(mc, mc.player, target)) return;

        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        Combat.afterAttack(target);
        lastAttackTick = currentTick;
    }

    /** Доступ из миксина: возвращает экземпляр модуля, если он существует. */
    public static SilentAim get() {
        return Combat.feature("silentaim", SilentAim.class);
    }
}
