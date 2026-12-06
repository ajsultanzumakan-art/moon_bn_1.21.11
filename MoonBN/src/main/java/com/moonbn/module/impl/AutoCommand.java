package com.moonbn.module.impl;

import com.moonbn.config.ExtraData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** АвтоКоманда: после входа на сервер по очереди отправляет твои команды (например, вход в режим). */
public class AutoCommand extends Feature {
    private final NumberSetting delay = number("delay", "Пауза после входа (секунды)", 3, 0, 60, 1);
    private final NumberSetting gap = number("gap", "Пауза между командами (секунды)", 2, 1, 30, 1);

    private int index = -1;
    private int wait;

    public AutoCommand() {
        super("autocommand", "Auto Command",
                "После входа на сервер по очереди отправляет сохранённые команды. Добавить: .автокоманда добавить /команда, "
                        + "список: .автокоманда список, очистить: .автокоманда очистить.",
                Category.MOVEMENT);
    }

    /** Вызывается при входе в мир. */
    public static void onJoin() {
        if (FeatureManager.get("autocommand") instanceof AutoCommand self && self.isEnabled() && !ExtraData.JOIN_COMMANDS.isEmpty()) {
            self.index = 0;
            self.wait = (int) (self.delay.get() * 20);
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (index < 0) return;
        if (wait-- > 0) return;
        if (index >= ExtraData.JOIN_COMMANDS.size() || mc.getNetworkHandler() == null) {
            index = -1;
            return;
        }
        String cmd = ExtraData.JOIN_COMMANDS.get(index++).trim();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        if (!cmd.isEmpty()) mc.getNetworkHandler().sendChatCommand(cmd);
        wait = (int) (gap.get() * 20);
    }
}
