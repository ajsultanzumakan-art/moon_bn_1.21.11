package com.moonbn.module.impl;

import com.moonbn.module.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Перезарядка предметов из хотбара и второй руки (жемчуг, хорус, щит, яблоки...) и заряд удара оружием. */
public class CooldownHud extends HudPanel {
    private final BooleanSetting attack = bool("attack", "Show Weapon Charge", true);
    private final BooleanSetting always = bool("always", "Show Weapon Charge When Full", false);

    public CooldownHud() {
        super("cooldownhud", "Cooldown HUD",
                "Показывает, сколько осталось до конца перезарядки предметов в хотбаре и второй руке "
                        + "(эндер-жемчуг, хорус, щит, золотые яблоки и др.), а также заряд удара оружием.",
                6, 324);
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        List<Line> out = new ArrayList<>();
        ClientPlayerEntity p = mc.player;
        if (p == null) return out;

        if (attack.get()) {
            float c = p.getAttackCooldownProgress(0.0f);
            if (c < 1.0f || always.get()) {
                out.add(new Line(String.format(Locale.ROOT, "Attack  %d%%", Math.round(c * 100)), c >= 1.0f ? 0xFF55FF77 : 0xFFFFD84D));
            }
        }
        Set<Item> seen = new HashSet<>();
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < 9; i++) stacks.add(p.getInventory().getStack(i));
        stacks.add(p.getOffHandStack());
        for (ItemStack st : stacks) {
            if (st.isEmpty() || !seen.add(st.getItem())) continue;
            float progress = p.getItemCooldownManager().getCooldownProgress(st, 0.0f);
            if (progress <= 0.0f) continue;
            out.add(new Line(String.format(Locale.ROOT, "%d%%", Math.round(progress * 100)), 0xFFFF8899, st));
        }
        if (out.isEmpty() && sample) {
            out.add(new Line("Attack  64%", 0xFFFFD84D));
            out.add(new Line("62%", 0xFFFF8899, new ItemStack(Items.ENDER_PEARL)));
        }
        return out;
    }
}
