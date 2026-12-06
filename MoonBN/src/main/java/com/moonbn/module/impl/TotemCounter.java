package com.moonbn.module.impl;

import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Считает, сколько тотемов потратил каждый противник (по пакету «тотем сработал»). Счётчик ведётся всегда, панель можно выключить. */
public class TotemCounter extends HudPanel {
    private static final Map<String, Integer> POPS = new HashMap<>();
    private static final Map<String, Long> LAST = new HashMap<>();

    private final NumberSetting maxPlayers = number("max", "Players Shown", 5, 1, 10, 1);
    private final NumberSetting forget = number("forget", "Hide After (seconds)", 120, 10, 600, 10);
    private final BooleanSetting mine = bool("mine", "Show My Totems Left", true);
    private final BooleanSetting notice = bool("notice", "Chat Notice On Pop", true);

    public TotemCounter() {
        super("totemcounter", "Totem Counter",
                "Сколько тотемов бессмертия уже потратил каждый противник рядом, а также сколько тотемов осталось у вас. "
                        + "Считается по сигналу сервера о срабатывании тотема.",
                6, 170);
    }

    public static int pops(String name) {
        return POPS.getOrDefault(name, 0);
    }

    public static void reset() {
        POPS.clear();
        LAST.clear();
    }

    /** Из миксина (главный поток): у сущности сработал тотем. */
    public static void onPop(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(e instanceof PlayerEntity p) || p == mc.player) return;
        String name = p.getName().getString();
        int n = POPS.merge(name, 1, Integer::sum);
        LAST.put(name, System.currentTimeMillis());
        TotemCounter self = Combat.feature("totemcounter", TotemCounter.class);
        if (self != null && self.isEnabled() && self.notice.get() && mc.player != null) {
            mc.player.sendMessage(Text.literal(name + " потратил тотем (" + n + ")").formatted(Formatting.GOLD), true);
        }
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        List<Line> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        List<Map.Entry<String, Long>> recent = new ArrayList<>(LAST.entrySet());
        recent.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        for (Map.Entry<String, Long> en : recent) {
            if (out.size() >= maxPlayers.getInt()) break;
            if (now - en.getValue() > forget.get() * 1000.0) continue;
            out.add(new Line(en.getKey() + "  " + POPS.getOrDefault(en.getKey(), 0), 0xFFFFD84D));
        }
        if (mine.get() && mc.player != null) {
            int left = 0;
            for (int i = 0; i < mc.player.getInventory().size(); i++) {
                if (mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) left += mc.player.getInventory().getStack(i).getCount();
            }
            out.add(new Line(String.format(Locale.ROOT, "My totems  %d", left), left > 0 ? 0xFF55FF77 : 0xFFFF5566));
        }
        if (out.isEmpty() && sample) out.add(new Line("Enemy  2", 0xFFFFD84D));
        if (!out.isEmpty() && sample && POPS.isEmpty()) out.add(0, new Line("Enemy  2", 0xFFFFD84D));
        return out;
    }
}
