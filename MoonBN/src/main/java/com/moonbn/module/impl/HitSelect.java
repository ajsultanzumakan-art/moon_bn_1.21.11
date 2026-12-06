package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;

/** ХитСелект: автоматические удары (КиллАура, ТаргетАура, ТриггерБот, Автокликер) идут только в выгодный момент. */
public class HitSelect extends Feature {
    private final NumberSetting minCooldown = number("cooldown", "Минимальная перезарядка оружия (0,5–1,0)", 0.9, 0.5, 1.0, 0.05);
    private final BooleanSetting waitHurt = bool("hurt", "Не бить, пока у цели идёт анимация урона", true);
    private final NumberSetting maxHurt = number("maxhurt", "Допустимое «время урона» цели (тики, 0 = строго)", 2, 0, 10, 1);
    private final NumberSetting gap = number("gap", "Минимальная пауза между ударами (тики)", 0, 0, 20, 1);

    private int sinceHit = 100;

    public HitSelect() {
        super("hitselect", "Hit Select",
                "Выбирает момент удара для всех автоматических ударов: ждёт перезарядку оружия, не бьёт в цель, "
                        + "пока у неё идёт анимация урона, и держит минимальную паузу между ударами.",
                Category.COMBAT);
    }

    @Override
    public void onTick(net.minecraft.client.MinecraftClient mc) {
        if (sinceHit < 1000) sinceHit++;
    }

    public static boolean check(ClientPlayerEntity player, LivingEntity target) {
        HitSelect self = Combat.feature("hitselect", HitSelect.class);
        if (self == null || !self.isEnabled()) return true;
        if (player.getAttackCooldownProgress(0.5f) < self.minCooldown.get()) return false;
        if (self.waitHurt.get() && target.hurtTime > self.maxHurt.getInt()) return false;
        if (self.sinceHit < self.gap.getInt()) return false;
        self.sinceHit = 0;
        return true;
    }
}
