package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** ТаргетАим: плавно наводит настоящую камеру на выбранную цель и часть тела. Отдельно от АимАссиста. */
public class TargetAim extends Feature {
    private final NumberSetting range = number("range", "Дальность обнаружения", 8.0, 2.0, 30.0, 0.5);
    private final NumberSetting fov = number("fov", "Угол обзора для выбора (градусы)", 120, 10, 360, 10);
    private final NumberSetting smooth = number("smooth", "Плавность (процентов, 0 = резко)", 40, 0, 95, 5);
    private final NumberSetting speed = number("speed", "Скорость поворота (градусы за тик)", 12, 1, 60, 1);
    private final NumberSetting part = number("part", "Часть тела: 1 голова, 2 грудь, 3 ноги, 4 ближайшая точка", 2, 1, 4, 1);
    private final NumberSetting priority = number("priority", "Приоритет: 1 ближе к прицелу, 2 ближе по дистанции, 3 меньше ХП", 1, 1, 3, 1);
    private final BooleanSetting useLock = bool("uselock", "Сначала целиться в цель, захваченную ТаргетАурой", true);
    private final BooleanSetting onlyAttack = bool("onlyattack", "Только при зажатой кнопке атаки", false);
    private final BooleanSetting players = bool("players", "Наводиться на игроков", true);
    private final BooleanSetting hostile = bool("hostile", "Наводиться на враждебных мобов", false);
    private final BooleanSetting passive = bool("passive", "Наводиться на мирных мобов", false);
    private final BooleanSetting walls = bool("walls", "Наводиться сквозь стены", false);
    private final BooleanSetting showTarget = bool("showtarget", "Показывать цель в ТаргетХУД и Таргет-ESP", true);

    public TargetAim() {
        super("targetaim", "Target Aim",
                "Плавно поворачивает камеру к цели: можно выбрать часть тела, приоритет цели, плавность и скорость. "
                        + "Камера двигается по-настоящему, как у АимАссиста, но выбор цели и части тела гибче. "
                        + "Если ТаргетАура захватила цель, наводится на неё.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.currentScreen != null || !player.isAlive()) return;
        if (onlyAttack.get() && !mc.options.attackKey.isPressed()) return;

        LivingEntity target = useLock.get() ? Combat.locked() : null;
        if (target != null && player.distanceTo(target) > range.get() + 4) target = null;
        if (target == null) target = select(mc, player);
        if (target == null) return;

        Vec3d eye = player.getEyePos();
        float[] wanted = Combat.anglesTo(eye, point(player, target));

        double factor = 1.0 - smooth.get() / 100.0;
        float step = (float) speed.get();
        float dYaw = MathHelper.wrapDegrees(wanted[0] - player.getYaw());
        float dPitch = wanted[1] - player.getPitch();
        player.setYaw(player.getYaw() + MathHelper.clamp((float) (dYaw * factor), -step, step));
        player.setPitch(MathHelper.clamp(player.getPitch() + MathHelper.clamp((float) (dPitch * factor), -step, step), -90.0f, 90.0f));

        if (showTarget.get()) TargetHud.setTarget(target);
    }

    private Vec3d point(ClientPlayerEntity player, LivingEntity t) {
        return switch (part.getInt()) {
            case 1 -> new Vec3d(t.getX(), t.getEyeY(), t.getZ());
            case 3 -> new Vec3d(t.getX(), t.getBodyY(0.15), t.getZ());
            case 4 -> new Vec3d(t.getX(), MathHelper.clamp(player.getEyeY(), t.getY() + 0.1, t.getY() + t.getHeight() - 0.1), t.getZ());
            default -> new Vec3d(t.getX(), t.getBodyY(0.6), t.getZ());
        };
    }

    private LivingEntity select(MinecraftClient mc, ClientPlayerEntity player) {
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        double maxAngle = fov.get() / 2.0;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !Combat.valid(player, living, players.get(), hostile.get(), passive.get())) continue;
            if (player.distanceTo(living) > range.get()) continue;
            if (!walls.get() && !player.canSee(living)) continue;

            double angle = Combat.angleTo(player, living.getBoundingBox().getCenter());
            if (angle > maxAngle) continue;

            double score = switch (priority.getInt()) {
                case 2 -> player.distanceTo(living);
                case 3 -> living.getHealth() + living.getAbsorptionAmount();
                default -> angle;
            };
            if (score < bestScore) {
                best = living;
                bestScore = score;
            }
        }
        return best;
    }
}
