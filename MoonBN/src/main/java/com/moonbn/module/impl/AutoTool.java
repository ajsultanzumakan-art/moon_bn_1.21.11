package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** АвтоИнструмент: когда ломаешь блок, берёт из хотбара самый быстрый инструмент. */
public class AutoTool extends Feature {
    private int previousSlot = -1;

    public AutoTool() {
        super("autotool", "Auto Tool",
                "Пока ты ломаешь блок, сам берёт из хотбара самый подходящий инструмент. "
                        + "Когда отпустишь кнопку, возвращает прежний слот.",
                Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        restore(mc);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        boolean mining = mc.currentScreen == null
                && mc.options.attackKey.isPressed()
                && mc.crosshairTarget instanceof BlockHitResult target
                && target.getType() == HitResult.Type.BLOCK;
        if (!mining) {
            restore(mc);
            return;
        }

        BlockHitResult hit = (BlockHitResult) mc.crosshairTarget;
        BlockState state = mc.world.getBlockState(hit.getBlockPos());
        PlayerInventory inv = player.getInventory();

        int best = inv.getSelectedSlot();
        float bestSpeed = inv.getStack(best).getMiningSpeedMultiplier(state);
        for (int i = 0; i < 9; i++) {
            float s = inv.getStack(i).getMiningSpeedMultiplier(state);
            if (s > bestSpeed + 0.01f) {
                bestSpeed = s;
                best = i;
            }
        }
        if (best != inv.getSelectedSlot()) {
            if (previousSlot < 0) previousSlot = inv.getSelectedSlot();
            inv.setSelectedSlot(best);
        }
    }

    private void restore(MinecraftClient mc) {
        if (previousSlot >= 0 && mc != null && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
        }
        previousSlot = -1;
    }
}
