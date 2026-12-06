package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;

/** Авто-щит: поднимает щит, когда рядом враг или тебя только что ударили. */
public class AutoShield extends Feature {
    private final NumberSetting range = number("range", "Поднимать щит, если враг ближе (блоки)", 5.0, 2.0, 12.0, 0.5);
    private final NumberSetting hold = number("hold", "Держать щит после удара по тебе (тики)", 20, 0, 60, 5);
    private final BooleanSetting onlyPlayers = bool("players", "Реагировать только на игроков", true);
    private final BooleanSetting lowerOnAttack = bool("lower", "Опускать щит, когда твой удар готов", true);

    private boolean pressed;
    private int holdLeft;

    public AutoShield() {
        super("autoshield", "Auto Shield",
                "Если щит в руке и рядом враг (или тебя только что ударили), удерживает «использовать» и поднимает щит. "
                        + "Опускает его, когда твой удар готов, чтобы ты мог бить. Щит нужен в любой руке.",
                Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        release(MinecraftClient.getInstance());
    }

    private void release(MinecraftClient mc) {
        if (pressed && mc != null && mc.options != null) mc.options.useKey.setPressed(false);
        pressed = false;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        boolean hasShield = player.getOffHandStack().isOf(Items.SHIELD) || player.getMainHandStack().isOf(Items.SHIELD);
        if (!hasShield || mc.currentScreen != null || AutoEat.isEating() || !player.isAlive()) {
            release(mc);
            return;
        }

        if (player.hurtTime > 0) holdLeft = hold.getInt();
        if (holdLeft > 0) holdLeft--;

        boolean enemyNear = false;
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!Combat.valid(player, living, true, !onlyPlayers.get(), false)) continue;
            if (player.distanceTo(living) <= range.get()) {
                enemyNear = true;
                break;
            }
        }

        boolean want = enemyNear || holdLeft > 0;
        if (want && lowerOnAttack.get() && enemyNear && player.getAttackCooldownProgress(0.5f) >= 1.0f
                && mc.options.attackKey.isPressed()) {
            want = false;
        }

        if (want) {
            mc.options.useKey.setPressed(true);
            pressed = true;
        } else {
            release(mc);
        }
    }
}
