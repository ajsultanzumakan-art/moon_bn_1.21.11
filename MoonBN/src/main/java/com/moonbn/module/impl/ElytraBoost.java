package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;

/**
 * Элитра-буст: по клавише запускает фейерверк, даже если он не в хотбаре.
 * Ищет в руках, потом в хотбаре, потом (по настройке) в инвентаре.
 * Назначь клавишу в настройках функции. Метод launch использует и «Преследование».
 */
public class ElytraBoost extends Feature {
    private final BooleanSetting fromInventory = bool("inventory", "Брать фейерверк из инвентаря", true);
    private final BooleanSetting message = bool("message", "Сообщать, если фейерверка нет", true);

    public ElytraBoost() {
        super("elytraboost", "Elytra Boost",
                "Назначь клавишу: по нажатию запускается фейерверк из рук, хотбара или инвентаря. "
                        + "Из инвентаря предмет временно перекладывается в руку, сервер видит это перекладывание.",
                Category.COMBAT);
        setEnabledSilently(true);
    }

    @Override
    public boolean hasCustomBind() {
        return true;
    }

    @Override
    public void onBindPressed(MinecraftClient mc) {
        if (!isEnabled()) return;
        launch(mc, true);
    }

    /** Запускает фейерверк. Возвращает false, если фейерверка нет. */
    public boolean launch(MinecraftClient mc, boolean report) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null) return false;

        PlayerInventory inv = player.getInventory();

        // 1. вторая рука
        if (player.getOffHandStack().isOf(Items.FIREWORK_ROCKET)) {
            mc.interactionManager.interactItem(player, Hand.OFF_HAND);
            player.swingHand(Hand.OFF_HAND);
            return true;
        }

        // 2. хотбар (в том числе уже выбранный слот)
        int previous = inv.getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            if (!inv.getStack(i).isOf(Items.FIREWORK_ROCKET)) continue;
            inv.setSelectedSlot(i);
            mc.interactionManager.interactItem(player, Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
            inv.setSelectedSlot(previous);
            return true;
        }

        // 3. основной инвентарь: меняем местами с текущим слотом хотбара, запускаем, возвращаем
        if (fromInventory.get()) {
            for (int j = 9; j < 36; j++) {
                if (!inv.getStack(j).isOf(Items.FIREWORK_ROCKET)) continue;
                int syncId = player.playerScreenHandler.syncId;
                mc.interactionManager.clickSlot(syncId, j, previous, SlotActionType.SWAP, player);
                mc.interactionManager.interactItem(player, Hand.MAIN_HAND);
                player.swingHand(Hand.MAIN_HAND);
                mc.interactionManager.clickSlot(syncId, j, previous, SlotActionType.SWAP, player);
                return true;
            }
        }

        if (report && message.get()) {
            player.sendMessage(Text.literal("moon_bn > Фейерверка нет").formatted(Formatting.RED), true);
        }
        return false;
    }
}
