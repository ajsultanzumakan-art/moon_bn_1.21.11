package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** АимАссист: плавно доводит камеру к ближайшей к прицелу цели. Камера поворачивается по-настоящему. */
public class AimAssist extends Feature {
    private final NumberSetting range = number("range", "Радиус", 4.5, 1.0, 8.0, 0.1);
    private final NumberSetting fov = number("fov", "Угол обзора (градусы)", 60, 10, 180, 5);
    private final NumberSetting speed = number("speed", "Скорость доводки (градусы за тик)", 4, 1, 30, 1);
    private final BooleanSetting onlyAttack = bool("onlyattack", "Только при зажатой кнопке атаки", true);
    private final BooleanSetting players = bool("players", "Наводиться на игроков", true);
    private final BooleanSetting hostile = bool("hostile", "Наводиться на враждебных мобов", true);
    private final BooleanSetting passive = bool("passive", "Наводиться на мирных мобов", false);
    private final BooleanSetting walls = bool("walls", "Наводиться сквозь стены", false);

    public AimAssist() {
        super("aimassist", "Aim Assist",
                "Плавно доводит прицел к ближайшей к нему цели в заданном секторе. Друзей игнорирует.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;
        if (mc.currentScreen != null || !player.isAlive()) return;
        if (onlyAttack.get() && !mc.options.attackKey.isPressed()) return;

        LivingEntity target = findTarget(mc, player);
        if (target == null) return;

        Vec3d eye = player.getEyePos();
        Vec3d to = Humanizer.aimPoint(target);
        double dx = to.x - eye.x;
        double dy = to.y - eye.y;
        double dz = to.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float wantedYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float wantedPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

        float step = Humanizer.rotStep((float) speed.get());
        float dYaw = MathHelper.clamp(MathHelper.wrapDegrees(wantedYaw - player.getYaw()), -step, step);
        float dPitch = MathHelper.clamp(wantedPitch - player.getPitch(), -step, step);

        player.setYaw(player.getYaw() + dYaw);
        player.setPitch(MathHelper.clamp(player.getPitch() + dPitch, -90.0f, 90.0f));
    }

    /** Цель с наименьшим углом до прицела в пределах сектора. */
    private LivingEntity findTarget(MinecraftClient mc, ClientPlayerEntity player) {
        Vec3d eye = player.getEyePos();
        double maxRange = range.get();
        double maxAngle = fov.get() / 2.0;
        LivingEntity best = null;
        double bestAngle = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !isValid(player, living)) continue;
            if (player.distanceTo(living) > maxRange) continue;
            if (!walls.get() && !player.canSee(living)) continue;

            Vec3d to = living.getBoundingBox().getCenter();
            double dx = to.x - eye.x;
            double dy = to.y - eye.y;
            double dz = to.z - eye.z;
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

            double yawDiff = Math.abs(MathHelper.wrapDegrees(yaw - player.getYaw()));
            double pitchDiff = Math.abs(pitch - player.getPitch());
            double angle = Math.sqrt(yawDiff * yawDiff + pitchDiff * pitchDiff);
            if (angle > maxAngle || angle >= bestAngle) continue;

            best = living;
            bestAngle = angle;
        }
        return best;
    }

    private boolean isValid(ClientPlayerEntity self, LivingEntity entity) {
        if (entity == self || !entity.isAlive() || entity instanceof ArmorStandEntity) return false;
        if (entity instanceof PlayerEntity other) {
            if (Friends.protects(other) || Teams.protects(self, other) || AntiBot.isBot(other)) return false;
            return players.get() && !other.isSpectator();
        }
        if (entity instanceof Monster) return hostile.get();
        return passive.get();
    }
}
