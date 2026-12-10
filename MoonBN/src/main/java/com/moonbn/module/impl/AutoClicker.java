package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;

**/** Автокликер: пока держишь кнопку атаки и целишься в существо, бьёт с заданной частотой. */
public class AutoClicker extends Feature {
    private final NumberSetting cps = number("cps", "Ударов в секунду", 8, 1, 20, 1);
    private final NumberSetting cpsJitter = number("cpsjitter", "Разброс CPS (±)", 2, 0, 8, 1);
    private final BooleanSetting cooldown = bool("cooldown", "Ждать перезарядку оружия вместо частоты", true);
    private final BooleanSetting holdOnly = bool("hold", "Только при зажатой кнопке атаки", true);
    private final BooleanSetting players = bool("players", "Бить игроков", true);
    private final BooleanSetting hostile = bool("hostile", "Бить враждебных мобов", true);
    private final BooleanSetting passive = bool("passive", "Бить мирных мобов", false);

    private double accumulated;

    public AutoClicker() {
        super("autoclicker", "Auto Clicker",
                "Пока зажата кнопка атаки и прицел на существе, бьёт сам: с равномерной частотой (ударов в секунду) "
                        + "или по готовности оружия. Друзей, свою команду и ботов не бьёт.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (!player.isAlive() || player.isUsingItem()) return;
        if (holdOnly.get() && !mc.options.attackKey.isPressed()) {
            accumulated = 0;
            return;
        }

        if (!(mc.targetedEntity instanceof LivingEntity target)
                || !Combat.valid(player, target, players.get(), hostile.get(), passive.get())) {
            accumulated = Math.min(accumulated, 1.0);
            return;
        }

        if (cooldown.get()) {
            if (player.getAttackCooldownProgress(0.5f) < 1.0f) return;
        } else {
            accumulated += Humanizer.cpsJitter(cps.get(), cpsJitter.get()) / 20.0;
            if (accumulated < 1.0) return;
            accumulated -= 1.0;
        }
        if (!Combat.allow(mc, player, target)) return;

        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(target);
    }
}