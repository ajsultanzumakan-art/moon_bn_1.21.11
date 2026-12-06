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
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Булава-аура: сама берёт булаву из хотбара и бьёт цель, как КиллАура.
 * По умолчанию бьёт, пока ты в воздухе: полёт на элитре, подброс ветровым зарядом, прыжок, падение.
 */
public class MaceAura extends Feature {
    private final NumberSetting range = number("range", "Радиус атаки", 3.0, 1.0, 6.0, 0.1);
    private final BooleanSetting onlyAir = bool("air", "Бить только в воздухе (элитра, подброс, падение)", true);
    private final NumberSetting minFall = number("fall", "Мин. высота падения (0 = любая)", 0.0, 0.0, 20.0, 0.5);
    private final BooleanSetting switchSlot = bool("switch", "Брать булаву из хотбара", true);
    private final BooleanSetting restore = bool("restore", "Возвращать прежний слот после удара", true);
    private final BooleanSetting lowestHp = bool("lowesthp", "Бить цель с наименьшим ХП", true);
    private final BooleanSetting players = bool("players", "Бить игроков", true);
    private final BooleanSetting hostile = bool("hostile", "Бить враждебных мобов", true);
    private final BooleanSetting walls = bool("walls", "Бить сквозь стены", false);

    public MaceAura() {
        super("maceaura", "Mace Aura",
                "Сама берёт булаву из хотбара и бьёт цель в радиусе, пока ты в воздухе: на элитре, после подброса "
                        + "ветровым зарядом, в прыжке и в падении. Сила смэш-удара зависит от высоты падения. "
                        + "Дальность удара ограничена сервером. Друзей не трогает.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem()) return;
        if (onlyAir.get() && player.isOnGround()) return;
        if (minFall.get() > 0 && player.fallDistance < minFall.get()) return;

        PlayerInventory inv = player.getInventory();
        int previous = inv.getSelectedSlot();
        int maceSlot = -1;
        if (player.getMainHandStack().isOf(Items.MACE)) {
            maceSlot = previous;
        } else if (switchSlot.get()) {
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i).isOf(Items.MACE)) {
                    maceSlot = i;
                    break;
                }
            }
        }
        if (maceSlot < 0) return;

        LivingEntity target = findTarget(mc, player);
        if (target == null) return;
        if (player.getAttackCooldownProgress(0.5f) < 1.0f) return;

        inv.setSelectedSlot(maceSlot);
        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(target);
        if (restore.get()) inv.setSelectedSlot(previous);
    }

    private LivingEntity findTarget(MinecraftClient mc, ClientPlayerEntity player) {
        Vec3d eye = player.getEyePos();
        double maxRange = range.get();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        double bestDistance = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !isValid(player, living)) continue;
            double distance = distanceToBox(eye, living.getBoundingBox());
            if (distance > maxRange) continue;
            if (!walls.get() && !player.canSee(living)) continue;

            double score = lowestHp.get() ? living.getHealth() + living.getAbsorptionAmount() : distance;
            if (score < bestScore || (score == bestScore && distance < bestDistance)) {
                best = living;
                bestScore = score;
                bestDistance = distance;
            }
        }
        return best;
    }

    private boolean isValid(ClientPlayerEntity self, LivingEntity entity) {
        if (entity == self || !entity.isAlive() || entity instanceof ArmorStandEntity) return false;
        if (entity instanceof PlayerEntity other) {
            if (Friends.protects(other)) return false;
            return players.get() && !other.isSpectator();
        }
        return entity instanceof Monster && hostile.get();
    }

    private static double distanceToBox(Vec3d point, Box box) {
        double x = MathHelper.clamp(point.x, box.minX, box.maxX);
        double y = MathHelper.clamp(point.y, box.minY, box.maxY);
        double z = MathHelper.clamp(point.z, box.minZ, box.maxZ);
        return point.distanceTo(new Vec3d(x, y, z));
    }
}
