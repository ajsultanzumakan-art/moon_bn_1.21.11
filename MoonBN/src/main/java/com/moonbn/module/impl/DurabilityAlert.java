package com.moonbn.module.impl;

import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Armor Warning: показывает на экране части брони (и предмет в руке) с низкой прочностью и один раз в заданное время предупреждает звуком. */
public class DurabilityAlert extends HudPanel {
    private final NumberSetting percent = number("percent", "Warn Below Durability (%)", 15, 3, 50, 1);
    private final BooleanSetting hand = bool("hand", "Check Held Item Too", true);
    private final BooleanSetting sound = bool("sound", "Warning Sound And Action Bar", true);
    private final NumberSetting cooldown = number("cooldown", "Repeat No More Often Than (seconds)", 30, 5, 300, 5);

    private final List<Line> low = new ArrayList<>();
    private int timer;
    private long lastAlert;

    public DurabilityAlert() {
        super("durabilityalert", "Armor Warning",
                "Предупреждает, когда броня или предмет в руке почти сломаны: панель на экране с процентом прочности по каждой части "
                        + "и звук с сообщением над хотбаром. Порог и частота повторов настраиваются.",
                6, 402);
    }

    private int percentLeft(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageable()) return 100;
        int max = stack.getMaxDamage();
        return max <= 0 ? 100 : (max - stack.getDamage()) * 100 / max;
    }

    private void check(MinecraftClient mc) {
        low.clear();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = mc.player.getEquippedStack(slot);
            int left = percentLeft(st);
            if (!st.isEmpty() && st.isDamageable() && left < percent.get()) {
                low.add(new Line(String.format(Locale.ROOT, "%d%%", left), 0xFFFF5566, st));
            }
        }
        ItemStack main = mc.player.getMainHandStack();
        if (hand.get() && !main.isEmpty() && main.isDamageable() && percentLeft(main) < percent.get()) {
            low.add(new Line(String.format(Locale.ROOT, "%d%%", percentLeft(main)), 0xFFFFD84D, main));
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || ++timer < 20) return;
        timer = 0;
        check(mc);
        if (low.isEmpty() || !sound.get()) return;
        if (System.currentTimeMillis() - lastAlert < cooldown.get() * 1000.0) return;
        lastAlert = System.currentTimeMillis();
        mc.player.sendMessage(Text.literal("Броня почти сломана!").formatted(Formatting.RED), true);
        HitSound.preview(9, 1.0f, 0.8f);
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        if (!low.isEmpty()) return new ArrayList<>(low);
        List<Line> demo = new ArrayList<>();
        if (sample) demo.add(new Line("9%", 0xFFFF5566, new ItemStack(net.minecraft.item.Items.DIAMOND_CHESTPLATE)));
        return demo;
    }
}
