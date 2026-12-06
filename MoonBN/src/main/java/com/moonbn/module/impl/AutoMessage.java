package com.moonbn.module.impl;

import com.moonbn.config.ExtraData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** АвтоСообщение: раз в заданное время отправляет в чат по очереди твои сообщения. Не ставь слишком часто, на серверах за спам кикают. */
public class AutoMessage extends Feature {
    private final NumberSetting interval = number("interval", "Интервал (секунды)", 120, 10, 3600, 10);
    private final BooleanSetting random = bool("random", "Выбирать сообщение случайно", false);

    private int timer;
    private int index;

    public AutoMessage() {
        super("automessage", "Auto Message",
                "Раз в заданное время отправляет сохранённые сообщения в чат. Добавить: .автосообщение добавить текст, "
                        + "список: .автосообщение список, очистить: .автосообщение очистить. Слишком частые сообщения на серверах считаются спамом.",
                Category.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        timer = 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (ExtraData.AUTO_MESSAGES.isEmpty() || mc.getNetworkHandler() == null) return;
        if (++timer < interval.get() * 20) return;
        timer = 0;
        int i = random.get() ? (int) (Math.random() * ExtraData.AUTO_MESSAGES.size()) : index++ % ExtraData.AUTO_MESSAGES.size();
        String text = ExtraData.AUTO_MESSAGES.get(i);
        if (text.startsWith("/")) mc.getNetworkHandler().sendChatCommand(text.substring(1));
        else mc.getNetworkHandler().sendChatMessage(text);
    }
}
