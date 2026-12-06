package com.moonbn.module.impl;

import com.moonbn.config.ExtraData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.NumberSetting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Locale;

/** АвтоГГ: когда в чате появляется одно из твоих слов-триггеров, через паузу отправляет твоё сообщение (по умолчанию gg). */
public class AutoGG extends Feature {
    private final NumberSetting delay = number("delay", "Пауза перед отправкой (секунды)", 1.0, 0.0, 10.0, 0.5);
    private final NumberSetting cooldown = number("cooldown", "Не чаще раза в (секунды)", 20, 5, 300, 5);

    private int pending = -1;
    private long lastSent;

    public AutoGG() {
        super("autogg", "Auto GG",
                "Отправляет в чат твоё сообщение, когда в чате появилось слово-триггер. Слова: .gg слово текст, сообщение: "
                        + ".gg текст сообщение, список: .gg список. Триггеры ты задаёшь сам, по умолчанию их нет.",
                Category.MOVEMENT);
    }

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) check(message.getString());
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> check(message.getString()));
    }

    private static void check(String text) {
        if (!(FeatureManager.get("autogg") instanceof AutoGG self) || !self.isEnabled() || self.pending >= 0) return;
        if (System.currentTimeMillis() - self.lastSent < self.cooldown.get() * 1000.0) return;
        String lower = text.toLowerCase(Locale.ROOT);
        for (String word : ExtraData.GG_WORDS) {
            if (!word.isEmpty() && lower.contains(word.toLowerCase(Locale.ROOT))) {
                self.pending = (int) Math.round(self.delay.get() * 20);
                return;
            }
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (pending < 0) return;
        if (pending-- > 0) return;
        pending = -1;
        if (mc.getNetworkHandler() != null && !ExtraData.ggMessage.isBlank()) {
            mc.getNetworkHandler().sendChatMessage(ExtraData.ggMessage);
            lastSent = System.currentTimeMillis();
        }
    }
}
