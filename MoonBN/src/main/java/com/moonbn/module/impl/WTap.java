package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** W-тап: после удара ненадолго отпускает «вперёд», чтобы следующий удар снова был спринтовым. */
public class WTap extends Feature {
    private final NumberSetting delay = number("delay", "Пауза после удара (тики)", 0, 0, 5, 1);
    private final NumberSetting duration = number("duration", "Сколько держать отпущенной (тики)", 2, 1, 6, 1);

    public WTap() {
        super("wtap", "W Tap",
                "После каждого удара на короткое время отпускает клавишу «вперёд», затем возвращает её, если ты её держишь. "
                        + "Сбрасывает спринт для сильного отбрасывания.",
                Category.COMBAT);
    }

    public static void onAttack() {
        WTap self = Combat.feature("wtap", WTap.class);
        if (self == null || !self.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Combat.hold(mc.options.forwardKey, false, self.delay.getInt(), self.duration.getInt());
    }
}
