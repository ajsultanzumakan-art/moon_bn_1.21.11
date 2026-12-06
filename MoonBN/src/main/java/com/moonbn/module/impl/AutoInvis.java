package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

/** Пьёт зелье невидимости из хотбара, когда рядом чужой игрок (или всегда, пока эффект не активен). Видимо для всех: игрок берёт зелье в руку. */
public class AutoInvis extends Feature {
    private final NumberSetting radius = number("radius", "Пить, если чужой игрок ближе (блоки, 0 = всегда)", 20, 0, 60, 1);
    private final BooleanSetting friends = bool("friends", "Не считать друзей угрозой", true);
    private final NumberSetting cooldown = number("cooldown", "Не чаще раза в (секунды)", 5, 1, 60, 1);
    private final BooleanSetting byName = bool("byname", "Узнавать зелье по названию («невидим», «invis»)", true);
    private final BooleanSetting notify = bool("notify", "Сообщать в строке над хотбаром", true);

    private boolean drinking;
    private int previousSlot = -1;
    private int ticks;
    private long lastDrink;
    private long lastWarn;

    public AutoInvis() {
        super("autoinvis", "Auto Invis",
                "Когда рядом чужой игрок и у вас нет невидимости, берёт зелье невидимости из хотбара, пьёт его и возвращает слот. "
                        + "Если зелья нет — пишет об этом.",
                Category.PVE);
    }

    @Override
    protected void onDisable() {
        finish(MinecraftClient.getInstance());
    }

    private void finish(MinecraftClient mc) {
        if (mc != null && mc.options != null && drinking) mc.options.useKey.setPressed(false);
        if (mc != null && mc.player != null && previousSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
            if (mc.getNetworkHandler() != null) mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(previousSlot));
        }
        drinking = false;
        previousSlot = -1;
        ticks = 0;
    }

    private boolean isInvisPotion(ItemStack stack) {
        if (stack.isEmpty() || !stack.isOf(Items.POTION)) return false;
        var contents = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (contents != null) {
            for (var effect : contents.getEffects()) {
                if (effect.getEffectType().equals(StatusEffects.INVISIBILITY)) return true;
            }
        }
        if (byName.get()) {
            String n = stack.getName().getString().toLowerCase(Locale.ROOT);
            return n.contains("невидим") || n.contains("invis");
        }
        return false;
    }

    private boolean threatNear(MinecraftClient mc, ClientPlayerEntity me) {
        double r = radius.get();
        if (r <= 0) return true;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == me || !p.isAlive() || p.isSpectator()) continue;
            if (friends.get() && FriendManager.isFriend(p.getName().getString())) continue;
            if (p.squaredDistanceTo(me) <= r * r) return true;
        }
        return false;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;

        if (drinking) {
            ticks++;
            if (mc.currentScreen != null || !player.isAlive() || ticks > 80 || (ticks > 5 && !player.isUsingItem())) {
                finish(mc);
            } else {
                mc.options.useKey.setPressed(true);
            }
            return;
        }

        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem()) return;
        if (player.hasStatusEffect(StatusEffects.INVISIBILITY)) return;
        if (System.currentTimeMillis() - lastDrink < cooldown.get() * 1000.0) return;
        if (!threatNear(mc, player)) return;

        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (isInvisPotion(player.getInventory().getStack(i))) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            if (notify.get() && System.currentTimeMillis() - lastWarn > 10000) {
                lastWarn = System.currentTimeMillis();
                player.sendMessage(Text.literal("Авто-невидимость: зелья невидимости нет в хотбаре").formatted(Formatting.RED), true);
            }
            return;
        }
        lastDrink = System.currentTimeMillis();
        previousSlot = player.getInventory().getSelectedSlot();
        player.getInventory().setSelectedSlot(slot);
        if (mc.getNetworkHandler() != null) mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        drinking = true;
        ticks = 0;
        mc.options.useKey.setPressed(true);
        if (notify.get()) player.sendMessage(Text.literal("Пью невидимость").formatted(Formatting.AQUA), true);
    }
}
