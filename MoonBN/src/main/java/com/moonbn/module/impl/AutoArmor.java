package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Авто-броня: надевает лучшую броню из инвентаря. */
public class AutoArmor extends Feature {
    private static final Item[][] RANKS = {
            {Items.NETHERITE_HELMET, Items.DIAMOND_HELMET, Items.IRON_HELMET, Items.CHAINMAIL_HELMET,
                    Items.GOLDEN_HELMET, Items.TURTLE_HELMET, Items.LEATHER_HELMET},
            {Items.NETHERITE_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.IRON_CHESTPLATE,
                    Items.CHAINMAIL_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.LEATHER_CHESTPLATE},
            {Items.NETHERITE_LEGGINGS, Items.DIAMOND_LEGGINGS, Items.IRON_LEGGINGS, Items.CHAINMAIL_LEGGINGS,
                    Items.GOLDEN_LEGGINGS, Items.LEATHER_LEGGINGS},
            {Items.NETHERITE_BOOTS, Items.DIAMOND_BOOTS, Items.IRON_BOOTS, Items.CHAINMAIL_BOOTS,
                    Items.GOLDEN_BOOTS, Items.LEATHER_BOOTS}
    };
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    // номера слотов брони в окне инвентаря игрока: шлем 5, нагрудник 6, штаны 7, ботинки 8
    private static final int[] SCREEN_SLOTS = {5, 6, 7, 8};

    private final BooleanSetting keepElytra = bool("elytra", "Не трогать элитру", true);
    private final NumberSetting delay = number("delay", "Задержка между заменами (тики)", 6, 1, 40, 1);

    private int cooldown;

    public AutoArmor() {
        super("autoarmor", "Auto Armor",
                "Надевает лучшую броню из инвентаря. Элитру на нагруднике по умолчанию не трогает. "
                        + "Сервер видит перекладывание предметов в инвентаре.",
                Category.COMBAT);
    }

    private static int rank(Item[] list, ItemStack stack) {
        if (stack.isEmpty()) return list.length;
        for (int i = 0; i < list.length; i++) {
            if (stack.isOf(list[i])) return i;
        }
        return -1; // неизвестный предмет: не трогаем
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        for (int s = 0; s < 4; s++) {
            ItemStack worn = player.getEquippedStack(SLOTS[s]);
            if (s == 1 && keepElytra.get() && worn.isOf(Items.ELYTRA)) continue;

            int wornRank = rank(RANKS[s], worn);
            if (wornRank < 0) continue;

            int bestSlot = -1;
            int bestRank = wornRank;
            for (int i = 0; i < 36; i++) {
                int r = rank(RANKS[s], player.getInventory().getStack(i));
                if (r >= 0 && r < bestRank) {
                    bestRank = r;
                    bestSlot = i;
                }
            }
            if (bestSlot < 0) continue;

            int syncId = player.playerScreenHandler.syncId;
            int invScreenSlot = bestSlot < 9 ? 36 + bestSlot : bestSlot;
            // взять новую вещь, положить в слот брони (старая окажется в руке), вернуть старую на место
            mc.interactionManager.clickSlot(syncId, invScreenSlot, 0, SlotActionType.PICKUP, player);
            mc.interactionManager.clickSlot(syncId, SCREEN_SLOTS[s], 0, SlotActionType.PICKUP, player);
            mc.interactionManager.clickSlot(syncId, invScreenSlot, 0, SlotActionType.PICKUP, player);
            cooldown = delay.getInt();
            return;
        }
    }
}
