package com.moonbn.module.impl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Общий выбор «текущей цели» для панелей Combat HUD: последняя битая, на кого смотрит прицел, иначе ближайший игрок. */
public final class PvPTarget {
    private PvPTarget() {}

    public static LivingEntity get(MinecraftClient mc, double nearRange) {
        if (mc.player == null || mc.world == null) return null;
        LivingEntity t = TargetHud.current(5);
        if (t != null) return t;
        Entity looked = mc.targetedEntity;
        if (looked instanceof LivingEntity le && le.isAlive()) return le;
        PlayerEntity best = null;
        double bestD = nearRange * nearRange;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !p.isAlive() || p.isSpectator()) continue;
            double d = p.squaredDistanceTo(mc.player);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }
}
