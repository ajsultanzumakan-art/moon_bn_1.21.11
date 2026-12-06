package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Сброс спринта: после удара прерывает спринт, не останавливая движения. */
public class SprintReset extends Feature {
    private final NumberSetting duration = number("duration", "Сколько держать спринт выключенным (тики)", 1, 1, 5, 1);

    public SprintReset() {
        super("sprintreset", "Sprint Reset",
                "После каждого удара на короткое время выключает спринт, не отпуская клавишу движения. "
                        + "Следующий удар снова приходится на начало спринта.",
                Category.COMBAT);
    }

    public static void onAttack() {
        SprintReset self = Combat.feature("sprintreset", SprintReset.class);
        if (self == null || !self.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) return;
        player.setSprinting(false);
        Combat.hold(mc.options.sprintKey, false, 0, self.duration.getInt());
    }
}
