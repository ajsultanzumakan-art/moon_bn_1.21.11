package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Авто-еда: когда голод ниже порога или ХП мало, берёт еду из хотбара, ест и возвращает прежний слот. */
public class AutoEat extends Feature {
    private static boolean eating;

    private final NumberSetting hunger = number("hunger", "Есть, когда сытость не больше (из 20)", 14, 1, 19, 1);
    private final BooleanSetting gapple = bool("gapple", "Есть золотые яблоки при низком ХП", true);
    private final NumberSetting gappleHealth = number("gapplehp", "Порог ХП для золотого яблока", 8, 1, 19, 1);
    private final BooleanSetting enchanted = bool("enchanted", "Можно есть зачарованные золотые яблоки", false);
    private final BooleanSetting safeOnly = bool("safe", "Не есть, пока рядом враг (кроме низкого ХП)", true);
    private final NumberSetting enemyRange = number("enemyrange", "Что считать «рядом» (блоки)", 8, 3, 20, 1);

    private int previousSlot = -1;
    private int ticks;

    public AutoEat() {
        super("autoeat", "Auto Eat",
                "Когда сытость упала до порога, берёт еду из хотбара, держит «использовать» до конца еды и возвращает слот. "
                        + "При низком ХП может съесть золотое яблоко. Тухлое, ядовитое и опасное не ест.",
                Category.COMBAT);
    }

    public static boolean isEating() {
        return eating;
    }

    @Override
    protected void onDisable() {
        finish(MinecraftClient.getInstance());
    }

    private void finish(MinecraftClient mc) {
        if (eating && mc != null && mc.options != null) mc.options.useKey.setPressed(false);
        if (previousSlot >= 0 && mc != null && mc.player != null) mc.player.getInventory().setSelectedSlot(previousSlot);
        eating = false;
        previousSlot = -1;
        ticks = 0;
    }

    private static boolean isBad(ItemStack stack) {
        return stack.isOf(Items.ROTTEN_FLESH) || stack.isOf(Items.SPIDER_EYE) || stack.isOf(Items.POISONOUS_POTATO)
                || stack.isOf(Items.PUFFERFISH) || stack.isOf(Items.CHORUS_FRUIT) || stack.isOf(Items.SUSPICIOUS_STEW);
    }

    private static boolean isGapple(ItemStack stack) {
        return stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        if (eating) {
            ticks++;
            if (mc.currentScreen != null || !player.isAlive() || ticks > 100 || (ticks > 5 && !player.isUsingItem())) {
                finish(mc);
            } else {
                mc.options.useKey.setPressed(true);
            }
            return;
        }

        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem() || mc.options.attackKey.isPressed()) return;

        float hp = player.getHealth() + player.getAbsorptionAmount();
        boolean lowHp = gapple.get() && hp <= gappleHealth.getInt();
        boolean hungry = player.getHungerManager().getFoodLevel() <= hunger.getInt() && player.getHungerManager().isNotFull();
        if (!lowHp && !hungry) return;

        if (safeOnly.get() && !lowHp && enemyNear(mc, player)) return;

        PlayerInventory inv = player.getInventory();
        int best = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.contains(DataComponentTypes.FOOD) || isBad(stack)) continue;
            if (stack.isOf(Items.ENCHANTED_GOLDEN_APPLE) && !enchanted.get()) continue;
            boolean gap = isGapple(stack);
            if (!gap && !hungry) continue;
            if (lowHp && gap) {
                best = i;
                break;
            }
            if (!gap && best < 0) best = i;
        }
        if (best < 0) return;

        previousSlot = inv.getSelectedSlot();
        inv.setSelectedSlot(best);
        mc.options.useKey.setPressed(true);
        eating = true;
        ticks = 0;
    }

    private boolean enemyNear(MinecraftClient mc, ClientPlayerEntity player) {
        for (Entity entity : mc.world.getEntities()) {
            if (entity instanceof LivingEntity living && Combat.valid(player, living, true, false, false)
                    && player.distanceTo(living) <= enemyRange.get()) {
                return true;
            }
        }
        return false;
    }
}
