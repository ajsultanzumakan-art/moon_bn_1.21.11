package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Авто-тотем: держит тотем бессмертия во второй руке. */
public class AutoTotem extends Feature {
    private final NumberSetting health = number("health", "Брать тотем при ХП ниже (0 = всегда)", 0, 0, 20, 1);
    private final NumberSetting delay = number("delay", "Задержка между перекладываниями (тики)", 4, 1, 20, 1);

    private int cooldown;

    public AutoTotem() {
        super("autototem", "Auto Totem",
                "Кладёт тотем бессмертия из инвентаря во вторую руку. Сервер видит перекладывание предметов в инвентаре.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (health.getInt() > 0 && player.getHealth() + player.getAbsorptionAmount() > health.getInt()) return;

        for (int i = 0; i < 36; i++) {
            if (!player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
            int slot = i < 9 ? 36 + i : i;
            mc.interactionManager.clickSlot(player.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, player);
            cooldown = delay.getInt();
            return;
        }
    }
}
