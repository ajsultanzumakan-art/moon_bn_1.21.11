package com.moonbn.bind;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class ItemUse {
    private ItemUse() {}

    /** Использует предмет: из текущей руки, из второй руки или из хотбара (с возвратом на прежний слот). */
    public static void use(MinecraftClient mc, String itemId) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null) return;

        Identifier id = Identifier.tryParse(itemId);
        Item item = id == null ? Items.AIR : Registries.ITEM.get(id);
        if (item == Items.AIR) {
            message(player, "Неизвестный предмет: " + itemId);
            return;
        }

        if (player.getMainHandStack().isOf(item)) {
            interact(mc, player, Hand.MAIN_HAND);
            return;
        }
        if (player.getOffHandStack().isOf(item)) {
            interact(mc, player, Hand.OFF_HAND);
            return;
        }

        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getStack(slot).isOf(item)) {
                int previous = inventory.getSelectedSlot();
                inventory.setSelectedSlot(slot);
                interact(mc, player, Hand.MAIN_HAND);
                inventory.setSelectedSlot(previous);
                return;
            }
        }

        message(player, "Предмет не найден в хотбаре: " + ItemPresets.nameOf(itemId));
    }

    private static void interact(MinecraftClient mc, ClientPlayerEntity player, Hand hand) {
        mc.interactionManager.interactItem(player, hand);
        player.swingHand(hand);
    }

    private static void message(ClientPlayerEntity player, String text) {
        player.sendMessage(Text.literal("moon_bn > " + text).formatted(Formatting.RED), true);
    }
}
