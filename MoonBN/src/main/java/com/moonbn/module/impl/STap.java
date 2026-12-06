package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** S-тап: после удара ненадолго делает шаг назад, чтобы увеличить дистанцию и сбросить спринт. */
public class STap extends Feature {
    private final NumberSetting delay = number("delay", "Пауза после удара (тики)", 0, 0, 5, 1);
    private final NumberSetting duration = number("duration", "Сколько держать шаг назад (тики)", 2, 1, 6, 1);

    public STap() {
        super("stap", "S Tap",
                "После каждого удара на короткое время нажимает «назад» вместо «вперёд», затем возвращает управление тебе. "
                        + "Отходит от цели и сбрасывает спринт. Не включай вместе с W-тапом.",
                Category.COMBAT);
    }

    public static void onAttack() {
        STap self = Combat.feature("stap", STap.class);
        if (self == null || !self.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Combat.hold(mc.options.forwardKey, false, self.delay.getInt(), self.duration.getInt());
        Combat.hold(mc.options.backKey, true, self.delay.getInt(), self.duration.getInt());
    }
}
