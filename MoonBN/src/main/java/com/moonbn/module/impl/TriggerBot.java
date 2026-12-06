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
import net.minecraft.util.Hand;

/** ТриггерБот: бьёт, когда твой прицел наведён на цель. Сам ничего не наводит. */
public class TriggerBot extends Feature {
    private final BooleanSetting cooldown = bool("cooldown", "Учитывать кулдаун оружия", true);
    private final NumberSetting delay = number("delay", "Задержка без кулдауна (тики)", 10, 1, 20, 1);
    private final BooleanSetting players = bool("players", "Бить игроков", true);
    private final BooleanSetting hostile = bool("hostile", "Бить враждебных мобов", true);
    private final BooleanSetting passive = bool("passive", "Бить мирных мобов", false);

    private int ticksSinceAttack;

    public TriggerBot() {
        super("triggerbot", "Trigger Bot",
                "Бьёт автоматически, когда прицел наведён на цель. Прицеливаешься ты сам. Друзей не бьёт.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem()) return;

        ticksSinceAttack++;

        Entity looked = mc.targetedEntity;
        if (!(looked instanceof LivingEntity target) || !isValid(player, target)) return;

        boolean ready = cooldown.get()
                ? player.getAttackCooldownProgress(0.5f) >= 1.0f
                : ticksSinceAttack >= delay.getInt();
        if (!ready || !Combat.allow(mc, player, target)) return;

        ticksSinceAttack = 0;
        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(target);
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
