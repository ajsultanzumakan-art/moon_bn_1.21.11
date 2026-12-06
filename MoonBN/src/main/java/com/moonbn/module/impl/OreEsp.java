package com.moonbn.module.impl;

import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;

/** Подсвечивает руды в радиусе рамками сквозь стены (только отрисовка на вашей стороне). */
public class OreEsp extends Feature {
    private final NumberSetting radius = number("radius", "Радиус поиска (блоки)", 16, 6, 32, 2);
    private final NumberSetting thickness = number("thickness", "Толщина линий", 1.5, 0.5, 4, 0.5);
    private final BooleanSetting diamond = bool("diamond", "Алмазы", true);
    private final BooleanSetting emerald = bool("emerald", "Изумруды", true);
    private final BooleanSetting gold = bool("gold", "Золото", true);
    private final BooleanSetting iron = bool("iron", "Железо", false);
    private final BooleanSetting redstone = bool("redstone", "Редстоун и лазурит", false);
    private final BooleanSetting coal = bool("coal", "Уголь и медь", false);
    private final BooleanSetting debris = bool("debris", "Древние обломки и кварц", true);

    private static final class Hit {
        final BlockPos pos;
        final int color;

        Hit(BlockPos pos, int color) {
            this.pos = pos;
            this.color = color;
        }
    }

    private volatile List<Hit> hits = new ArrayList<>();
    private int timer;

    public OreEsp() {
        super("oreesp", "Ore ESP",
                "Рамки вокруг выбранных руд в радиусе — видны сквозь стены. Ничего не отправляет на сервер, только рисует у вас.",
                Category.PVE);
    }

    private int colorOf(Block b) {
        if (diamond.get() && (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE)) return 0xFF55E5FF;
        if (emerald.get() && (b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE)) return 0xFF3DDC84;
        if (gold.get() && (b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE)) return 0xFFFFD84A;
        if (iron.get() && (b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE)) return 0xFFE0B090;
        if (redstone.get() && (b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE
                || b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE)) return 0xFFFF4444;
        if (coal.get() && (b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE
                || b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE)) return 0xFF999999;
        if (debris.get() && (b == Blocks.ANCIENT_DEBRIS || b == Blocks.NETHER_QUARTZ_ORE)) return 0xFFB0603A;
        return 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        if (++timer < 15) return;
        timer = 0;
        int r = radius.getInt();
        BlockPos c = mc.player.getBlockPos();
        List<Hit> found = new ArrayList<>();
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                    int col = colorOf(mc.world.getBlockState(m).getBlock());
                    if (col != 0) found.add(new Hit(m.toImmutable(), col));
                    if (found.size() > 400) {
                        hits = found;
                        return;
                    }
                }
            }
        }
        hits = found;
    }

    @Override
    public void onWorld() {
        WorldDraw.walls(true);
        for (Hit h : hits) {
            WorldDraw.outlineBox(new Box(h.pos), h.color, thickness.get());
        }
    }
}
