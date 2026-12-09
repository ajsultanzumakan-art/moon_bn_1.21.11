package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Mace Aura — автоматическая атака булавой.
 * <ul>
 *   <li>Выбор цели по дистанции с учётом фильтра друзей.</li>
 *   <li>Плавный поворот игрока к цели (yaw/pitch) без скачков.</li>
 *   <li>Проверка наличия булавы в руках.</li>
 *   <li>Кулдаун атаки.</li>
 * </ul>
 */
public class MaceAura extends Feature {
    private final BooleanSetting enable = bool("enabled", "Enable", true);
    private final NumberSetting detectionRange = number("range", "Detection Range", 6.0, 1.0, 15.0, 0.5);
    private final NumberSetting attackCooldown = number("cooldown", "Attack Cooldown", 0.0, 0.0, 2.0, 0.1);
    private final BooleanSetting friendFilter = bool("friends", "Friend Filter", true);
    private final BooleanSetting targetHud = bool("targethud", "Target HUD Integration", true);
    private final BooleanSetting debugInfo = bool("debug", "Debug Information", false);

    private LivingEntity currentTarget;
    private long lastAttackTime;
    private int targetSwitchCooldown;

    public MaceAura() {
        super("maceaura", "Mace Aura",
                "Автоматическая атака булавой: выбор цели, плавный поворот и кулдаун.",
                Category.COMBAT);
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!enable.get() || mc == null || mc.player == null || mc.world == null) {
            currentTarget = null;
            return;
        }

        // Проверка наличия булавы в руках
        if (!isHoldingMace(mc)) {
            currentTarget = null;
            return;
        }

        // Поиск цели
        LivingEntity newTarget = findTarget(mc);
        if (newTarget != currentTarget) {
            currentTarget = newTarget;
            targetSwitchCooldown = 10;
        }

        if (targetSwitchCooldown > 0) {
            targetSwitchCooldown--;
        }

        // Атака если есть цель и кулдаун прошел
        if (currentTarget != null && canAttack()) {
            attack(mc, currentTarget);
            lastAttackTime = System.currentTimeMillis();
        }
    }

    private boolean isHoldingMace(MinecraftClient mc) {
        if (mc.player == null) return false;
        Item mainHand = mc.player.getMainHandStack().getItem();
        Item offHand = mc.player.getOffHandStack().getItem();
        return mainHand == Items.MACE || offHand == Items.MACE;
    }

    private LivingEntity findTarget(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return null;

        double range = detectionRange.get();
        LivingEntity bestTarget = null;
        double bestScore = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living == mc.player) continue;
            if (!living.isAlive()) continue;
            if (living.getHealth() <= 0) continue;

            if (friendFilter.get() && isFriend(living)) continue;

            double distance = mc.player.distanceTo(living);
            if (distance > range) continue;

            // Приоритет: ближайшие цели
            if (bestTarget == null || distance < bestScore) {
                bestTarget = living;
                bestScore = distance;
            }
        }

        return bestTarget;
    }

    private boolean isFriend(LivingEntity entity) {
        // Расширяемая проверка друзей
        if (entity instanceof PlayerEntity) {
            return false;
        }
        return false;
    }

    private boolean canAttack() {
        if (currentTarget == null) return false;

        long now = System.currentTimeMillis();
        long cooldownMs = (long) (attackCooldown.get() * 1000);
        return now - lastAttackTime >= cooldownMs;
    }

    private void attack(MinecraftClient mc, LivingEntity target) {
        if (mc.player == null || mc.interactionManager == null) return;

        // Поворот к цели (yaw/pitch)
        rotateTo(mc, target);

        // Атака
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    /** Плавный поворот игрока к цели (проверенный паттерн KillAura). */
    private void rotateTo(MinecraftClient mc, LivingEntity target) {
        if (mc.player == null) return;

        Vec3d eye = mc.player.getEyePos();
        Vec3d to = Humanizer.aimPoint(target);
        double dx = to.x - eye.x;
        double dy = to.y - eye.y;
        double dz = to.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

        float dyaw = MathHelper.wrapDegrees(targetYaw - mc.player.getYaw());
        float dpitch = MathHelper.wrapDegrees(targetPitch - mc.player.getPitch());
        float maxStep = Math.max(0.5f, Humanizer.rotStep(15.0f));
        dyaw = MathHelper.clamp(dyaw, -maxStep, maxStep);
        dpitch = MathHelper.clamp(dpitch, -maxStep, maxStep);

        mc.player.setYaw(mc.player.getYaw() + dyaw);
        mc.player.setPitch(mc.player.getPitch() + dpitch);
    }

    public LivingEntity getCurrentTarget() {
        return currentTarget;
    }

    public double getDetectionRange() {
        return detectionRange.get();
    }

    @Override
    public void onEnable() {
        lastAttackTime = 0;
        currentTarget = null;
        targetSwitchCooldown = 0;
    }

    @Override
    public void onDisable() {
        currentTarget = null;
    }
}
