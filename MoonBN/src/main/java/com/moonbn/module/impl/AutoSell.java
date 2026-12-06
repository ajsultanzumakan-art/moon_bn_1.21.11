package com.moonbn.module.impl;

import com.moonbn.config.ExtraData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Когда инвентарь заполнен, отправляет вашу команду продажи (например, /sell all). Команду задаёте вы: .автопродажа /команда */
public class AutoSell extends Feature {
    private final NumberSetting fill = number("fill", "Продавать, когда занято слотов (процентов)", 90, 30, 100, 5);
    private final NumberSetting interval = number("interval", "Не чаще раза в (секунды)", 20, 5, 600, 5);

    private long last;
    private long lastWarn;

    public AutoSell() {
        super("autosell", "Auto Sell",
                "Когда инвентарь заполнен на заданный процент, отправляет вашу команду продажи. "
                        + "Команда зависит от сервера, поэтому задайте её сами: .автопродажа /sell all",
                Category.PVE);
    }

    public static int fillPercent(ClientPlayerEntity p) {
        int used = 0;
        for (int i = 0; i < 36; i++) if (!p.getInventory().getStack(i).isEmpty()) used++;
        return used * 100 / 36;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.getNetworkHandler() == null || mc.currentScreen != null) return;
        if (player.age % 20 != 0) return;
        String cmd = ExtraData.sellCommand == null ? "" : ExtraData.sellCommand.trim();
        if (cmd.isEmpty()) {
            if (System.currentTimeMillis() - lastWarn > 30000) {
                lastWarn = System.currentTimeMillis();
                player.sendMessage(Text.literal("Авто-продажа: команда не задана. Напишите .автопродажа /команда").formatted(Formatting.RED), true);
            }
            return;
        }
        if (fillPercent(player) < fill.get()) return;
        if (System.currentTimeMillis() - last < interval.get() * 1000.0) return;
        last = System.currentTimeMillis();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        mc.getNetworkHandler().sendChatCommand(cmd);
        player.sendMessage(Text.literal("Авто-продажа: отправил /" + cmd).formatted(Formatting.GREEN), true);
    }
}
