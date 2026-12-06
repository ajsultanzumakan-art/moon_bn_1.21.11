package com.moonbn.module.impl;

import net.minecraft.client.network.ClientPlayerEntity;

/** Мелкие общие проверки. */
final class Util {
    private Util() {}

    /** Раскрыта ли элитра. Проверка по имени позы, чтобы не зависеть от переименований в маппингах. */
    static boolean isGliding(ClientPlayerEntity player) {
        String pose = player.getPose().name();
        return pose.equals("GLIDING") || pose.equals("FALL_FLYING");
    }
}
