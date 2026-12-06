package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/** Полная яркость через локальное ночное зрение (другие игроки эффект не видят). */
public class Fullbright extends Feature {
    public Fullbright() {
        super("fullbright", "Fullbright",
                "Убирает темноту: всё видно как днём. Работает через ночное зрение только на вашем клиенте.",
                Category.VISUAL);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null) return;
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.NIGHT_VISION, 1000, 0, false, false, false));
    }

    @Override
    protected void onDisable() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }
}
