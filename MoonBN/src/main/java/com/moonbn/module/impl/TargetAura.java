package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.hw.Hw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;

/**
 * ТаргетАура: бьёт только одну захваченную цель. Захват: клавиша функции (цель под прицелом или ближайший игрок)
 * или автоматически. Остальных, даже стоящих ближе, не трогает.
 */
public class TargetAura extends Feature {
    private final NumberSetting range = number("range", "Радиус удара", 3.0, 1.0, 6.0, 0.1);
    private final NumberSetting lockRange = number("lockrange", "Дальность захвата цели", 12, 4, 40, 1);
    private final BooleanSetting autoLock = bool("autolock", "Захватывать ближайшего игрока сама", false);
    private final BooleanSetting cooldown = bool("cooldown", "Учитывать кулдаун оружия", true);
    private final NumberSetting delay = number("delay", "Задержка без кулдауна (тики)", 10, 1, 20, 1);
    private final BooleanSetting walls = bool("walls", "Бить сквозь стены", false);
    private final BooleanSetting camera = bool("camera", "Поворачивать камеру к цели", false);
    private final BooleanSetting playersOnly = bool("playersonly", "Захватывать только игроков", true);

    private int ticks;

    public TargetAura() {
        super("targetaura", "Target Aura",
                "Бьёт только одну захваченную цель. Клавиша функции: захватить игрока под прицелом или ближайшего, "
                        + "повторное нажатие снимает захват. Цель видна в ТаргетХУД и Таргет-ESP, ею же занимается ТаргетАим.",
                Category.COMBAT);
    }

    @Override
    public boolean hasCustomBind() {
        return true;
    }

    @Override
    public void onBindPressed(MinecraftClient mc) {
        if (!isEnabled() || mc.player == null) return;
        if (Combat.locked() != null) {
            Combat.setLocked(null);
            Hw.alert("Цель снята", Formatting.YELLOW, false);
            return;
        }
        LivingEntity found = pick(mc, mc.player);
        if (found == null) {
            Hw.alert("Нет подходящей цели рядом", Formatting.RED, false);
            return;
        }
        Combat.setLocked(found);
        Hw.alert("Цель захвачена: " + found.getName().getString(), Formatting.GREEN, false);
    }

    @Override
    protected void onDisable() {
        Combat.setLocked(null);
    }

    private LivingEntity pick(MinecraftClient mc, ClientPlayerEntity player) {
        Entity looked = mc.targetedEntity;
        if (looked instanceof LivingEntity l && Combat.valid(player, l, true, !playersOnly.get(), !playersOnly.get())) return l;

        LivingEntity best = null;
        double bestAngle = Double.MAX_VALUE;
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!Combat.valid(player, living, true, !playersOnly.get(), !playersOnly.get())) continue;
            if (player.distanceTo(living) > lockRange.get()) continue;
            double angle = Combat.angleTo(player, living.getBoundingBox().getCenter());
            if (angle < bestAngle) {
                best = living;
                bestAngle = angle;
            }
        }
        return best;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem()) return;
        ticks++;

        LivingEntity target = Combat.locked();
        if (target != null && player.distanceTo(target) > lockRange.get() + 8) {
            Combat.setLocked(null);
            target = null;
        }
        if (target == null && autoLock.get()) {
            target = pick(mc, player);
            if (target != null) Combat.setLocked(target);
        }
        if (target == null) return;

        if (Combat.distanceToBox(player.getEyePos(), target.getBoundingBox()) > range.get()) return;
        if (!walls.get() && !player.canSee(target)) return;

        if (camera.get()) {
            float[] a = Combat.anglesTo(player.getEyePos(), target.getBoundingBox().getCenter());
            player.setYaw(a[0]);
            player.setPitch(a[1]);
        }

        boolean ready = cooldown.get() ? player.getAttackCooldownProgress(0.5f) >= 1.0f : ticks >= delay.getInt();
        if (!ready || !Combat.allow(mc, player, target)) return;

        ticks = 0;
        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(target);
    }
}
