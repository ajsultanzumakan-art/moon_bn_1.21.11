package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;

/** Когда поплавок резко тонет — вытаскивает улов и забрасывает удочку снова. Удочка должна быть в руке. */
public class AutoFish extends Feature {
    private final NumberSetting recast = number("recast", "Пауза перед новым забросом (тики)", 20, 5, 100, 1);
    private final NumberSetting sensitivity = number("sens", "Чувствительность поклёвки (меньше — чувствительнее)", 0.08, 0.03, 0.25, 0.01);
    private final BooleanSetting autoCast = bool("cast", "Забрасывать, если поплавка нет", true);
    private final BooleanSetting notify = bool("notify", "Сообщать об уловах в строке над хотбаром", false);

    private int castAge;
    private int wait;
    private int caught;

    public AutoFish() {
        super("autofish", "Auto Fish",
                "Держите удочку в руке: функция сама забрасывает, ждёт поклёвки по движению поплавка, вытаскивает улов и забрасывает снова.",
                Category.PVE);
    }

    @Override
    protected void onEnable() {
        castAge = 0;
        wait = 0;
        caught = 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (!player.getMainHandStack().isOf(Items.FISHING_ROD)) return;

        if (wait > 0) {
            wait--;
            return;
        }
        FishingBobberEntity hook = player.fishHook;
        if (hook == null) {
            castAge = 0;
            if (autoCast.get()) {
                mc.interactionManager.interactItem(player, Hand.MAIN_HAND);
                player.swingHand(Hand.MAIN_HAND);
                wait = 10;
            }
            return;
        }
        castAge++;
        if (castAge < 30 || !hook.isTouchingWater()) return;
        if (hook.getVelocity().y < -sensitivity.get()) {
            mc.interactionManager.interactItem(player, Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
            caught++;
            castAge = 0;
            wait = recast.getInt();
            if (notify.get()) player.sendMessage(Text.literal("Авто-рыбалка: поклёвок " + caught).formatted(Formatting.AQUA), true);
        }
    }
}
