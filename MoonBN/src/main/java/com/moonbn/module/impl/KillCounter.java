package com.moonbn.module.impl;

import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.List;

/** Считает убийства: если цель, которую вы били, умерла в течение нескольких секунд после удара. */
public class KillCounter extends HudPanel {
    private static LivingEntity watched;
    private static long watchedAt;
    private static int kills;
    private static int streak;

    private final NumberSetting window = number("window", "Count Kill Within (seconds)", 5, 1, 15, 1);
    private final BooleanSetting playersOnly = bool("playersonly", "Players Only", true);
    private final BooleanSetting showStreak = bool("streak", "Show Streak", true);

    private boolean wasDead;

    public KillCounter() {
        super("killcounter", "Kill Counter",
                "Счётчик убийств за сессию: засчитывается, когда цель, которую вы ударили, умерла в течение заданного времени. "
                        + "Серия обнуляется, когда умираете вы.",
                6, 288);
    }

    public static void watch(LivingEntity target) {
        watched = target;
        watchedAt = System.currentTimeMillis();
    }

    public static void reset() {
        kills = 0;
        streak = 0;
        watched = null;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;
        boolean dead = !mc.player.isAlive();
        if (dead && !wasDead) streak = 0;
        wasDead = dead;

        LivingEntity t = watched;
        if (t == null) return;
        if (System.currentTimeMillis() - watchedAt > window.get() * 1000.0) {
            watched = null;
            return;
        }
        if (t.isAlive() && t.getHealth() > 0.0f && !t.isRemoved()) return;
        watched = null;
        if (playersOnly.get() && !(t instanceof PlayerEntity)) return;
        kills++;
        streak++;
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        List<Line> out = new ArrayList<>();
        if (kills <= 0 && !sample) return out;
        out.add(new Line("Kills  " + (kills > 0 ? kills : 4), 0xFFFFFFFF));
        if (showStreak.get()) out.add(new Line("Streak  " + (streak > 0 ? streak : 2), 0xFF9096A8));
        return out;
    }
}
