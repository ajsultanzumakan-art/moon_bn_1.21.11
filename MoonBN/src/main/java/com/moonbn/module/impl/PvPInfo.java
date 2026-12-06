package com.moonbn.module.impl;

import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Подробности о выбранной цели текстом: ХП, броня и её прочность, дистанция, тотемы, пинг, предмет в руке. */
public class PvPInfo extends HudPanel {
    private final NumberSetting near = number("near", "Search Range (blocks)", 20, 4, 60, 1);
    private final BooleanSetting health = bool("health", "Health", true);
    private final BooleanSetting armor = bool("armor", "Armor & Durability", true);
    private final BooleanSetting distance = bool("distance", "Distance", true);
    private final BooleanSetting totems = bool("totems", "Totem Pops", true);
    private final BooleanSetting ping = bool("ping", "Ping", true);
    private final BooleanSetting held = bool("held", "Held Item", true);

    public PvPInfo() {
        super("pvpinfo", "PvP Info",
                "Текстовая сводка по цели (кого бьёте, на кого смотрите или ближайший игрок): ХП, очки брони и прочность, "
                        + "дистанция, потраченные тотемы, пинг и предмет в руке.",
                150, 170);
    }

    @Override
    protected String title() {
        return "PvP Info";
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        List<Line> out = new ArrayList<>();
        LivingEntity t = PvPTarget.get(mc, near.get());
        if (t == null) {
            if (sample) {
                out.add(new Line("Target", 0xFFFFFFFF));
                out.add(new Line("HP  20.0", 0xFF55FF77));
            }
            return out;
        }
        out.add(new Line(t.getName().getString(), 0xFFFFFFFF));
        if (health.get()) {
            float hp = t.getHealth() + t.getAbsorptionAmount();
            float f = hp / Math.max(1f, t.getMaxHealth());
            out.add(new Line(String.format(Locale.ROOT, "HP  %.1f", hp), f > 0.5f ? 0xFF55FF77 : f > 0.25f ? 0xFFFFD84D : 0xFFFF5566));
        }
        if (armor.get()) {
            int pieces = 0;
            double sum = 0;
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack st = t.getEquippedStack(s);
                if (st.isEmpty()) continue;
                pieces++;
                sum += st.getMaxDamage() > 0 ? 100.0 * (st.getMaxDamage() - st.getDamage()) / st.getMaxDamage() : 100.0;
            }
            out.add(new Line(String.format(Locale.ROOT, "Armor  %d (%d pcs, %d%%)", t.getArmor(), pieces,
                    pieces == 0 ? 0 : Math.round(sum / pieces)), 0xFF9096A8));
        }
        if (distance.get() && mc.player != null) out.add(new Line(String.format(Locale.ROOT, "Distance  %.1f", mc.player.distanceTo(t)), 0xFF9096A8));
        if (totems.get() && t instanceof PlayerEntity p) out.add(new Line("Totem pops  " + TotemCounter.pops(p.getName().getString()), 0xFFFFD84D));
        if (ping.get() && t instanceof PlayerEntity p && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
            if (entry != null) out.add(new Line("Ping  " + entry.getLatency(), 0xFF9096A8));
        }
        if (held.get() && !t.getMainHandStack().isEmpty()) {
            out.add(new Line(t.getMainHandStack().getName().getString(), 0xFFFFFFFF, t.getMainHandStack()));
        }
        return out;
    }
}
