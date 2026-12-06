package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Скаффолд: сам ставит блок под ногами, когда там пусто. Блоки берёт из хотбара. */
public class Scaffold extends Feature {
    private final NumberSetting delay = number("delay", "Пауза между блоками (тики)", 0, 0, 5, 1);
    private final BooleanSetting restore = bool("restore", "Возвращать прежний слот", true);
    private final BooleanSetting notSneaking = bool("nosneak", "Не ставить, пока ты приседаешь", true);

    private int cooldown;

    public Scaffold() {
        super("scaffold", "Scaffold",
                "Ставит блоки под ноги, когда ты идёшь над пустотой. Нужны целые блоки в хотбаре "
                        + "(песок и гравий не берёт). Удобно для мостов.",
                Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || Util.isGliding(player)) return;
        if (notSneaking.get() && player.isSneaking()) return;

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        BlockPos below = BlockPos.ofFloored(player.getX(), player.getY() - 0.5, player.getZ());
        if (!mc.world.getBlockState(below).isReplaceable()) return;

        PlayerInventory inv = player.getInventory();
        int slot = findBlockSlot(mc, inv, below);
        if (slot < 0) return;

        Direction[] order = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction dir : order) {
            BlockPos neighbor = below.offset(dir);
            BlockState state = mc.world.getBlockState(neighbor);
            if (state.isReplaceable()) continue;

            Direction face = dir.getOpposite();
            Vec3d point = Vec3d.ofCenter(neighbor).add(face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            BlockHitResult hit = new BlockHitResult(point, face, neighbor, false);

            int previous = inv.getSelectedSlot();
            inv.setSelectedSlot(slot);
            mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            player.swingHand(Hand.MAIN_HAND);
            if (restore.get()) inv.setSelectedSlot(previous);
            cooldown = delay.getInt();
            return;
        }
    }

    private int findBlockSlot(MinecraftClient mc, PlayerInventory inv, BlockPos pos) {
        // Сначала берём блок из руки, чтобы не менять слот лишний раз
        int current = inv.getSelectedSlot();
        if (isUsable(mc, inv.getStack(current), pos)) return current;
        for (int i = 0; i < 9; i++) {
            if (isUsable(mc, inv.getStack(i), pos)) return i;
        }
        return -1;
    }

    private boolean isUsable(MinecraftClient mc, ItemStack stack, BlockPos pos) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) return false;
        Block block = item.getBlock();
        if (block instanceof FallingBlock) return false;
        return block.getDefaultState().isFullCube(mc.world, pos);
    }
}
