package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Стилер: открыл сундук, и всё содержимое само переносится в инвентарь. */
public class ChestStealer extends Feature {
    private final NumberSetting delay = number("delay", "Пауза между предметами (тики)", 2, 0, 10, 1);
    private final BooleanSetting close = bool("close", "Закрывать, когда пусто", true);
    private final BooleanSetting anyMenu = bool("any", "Брать и из серверных меню (осторожно)", false);

    private int cooldown;
    private int armedTicks;
    private boolean screenWasOpen;
    private boolean opened;

    public ChestStealer() {
        super("cheststealer", "Chest Stealer",
                "Открываешь сундук, бочку, шалкер или эндер-сундук, и предметы сами переносятся в инвентарь. "
                        + "Серверные меню (магазины, наборы) по умолчанию не трогает.",
                Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;
        // «Взводим» стилер, пока ты жмёшь «использовать» на контейнере: меню, открытые командами, не трогаем
        if (armedTicks > 0) armedTicks--;
        if (mc.currentScreen == null && mc.options.useKey.isPressed() && isRealContainer(mc)) armedTicks = 30;

        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) {
            cooldown = 0;
            screenWasOpen = false;
            return;
        }
        if (!screenWasOpen) {
            screenWasOpen = true;
            opened = armedTicks > 0;
        }
        if (HwAutoBuy.isRunning()) return;

        ScreenHandler handler = screen.getScreenHandler();
        int size;
        if (handler instanceof GenericContainerScreenHandler generic) size = generic.getRows() * 9;
        else if (handler instanceof ShulkerBoxScreenHandler) size = 27;
        else return;

        if (!anyMenu.get() && !opened) return;

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        for (int i = 0; i < size; i++) {
            if (handler.getSlot(i).hasStack()) {
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, player);
                cooldown = delay.getInt();
                return;
            }
        }
        if (close.get()) player.closeHandledScreen();
    }

    private boolean isRealContainer(MinecraftClient mc) {
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return false;
        BlockEntity be = mc.world.getBlockEntity(hit.getBlockPos());
        return be instanceof ChestBlockEntity || be instanceof ShulkerBoxBlockEntity
                || be instanceof BarrelBlockEntity || be instanceof EnderChestBlockEntity;
    }
}
