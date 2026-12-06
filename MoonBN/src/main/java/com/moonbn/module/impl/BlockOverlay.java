package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;

/** Своя подсветка блока, на который ты смотришь: заливка и контур нужной толщины и цвета. */
public class BlockOverlay extends Feature {
    private final NumberSetting colorMode = number("color", "Цвет: 1 акцентный, 2 радуга, 3 белый", 1, 1, 3, 1);
    private final NumberSetting alpha = number("alpha", "Непрозрачность контура (в процентах)", 90, 10, 100, 5);
    private final NumberSetting fill = number("fill", "Заливка (в процентах, 0 = без)", 20, 0, 80, 5);
    private final NumberSetting thickness = number("thickness", "Толщина контура", 2.0, 0.5, 5.0, 0.5);
    private final BooleanSetting pulse = bool("pulse", "Пульсация заливки", true);

    public BlockOverlay() {
        super("blockoverlay", "Block Overlay",
                "Рисует вокруг блока, на который ты смотришь, заливку и контур своего цвета и толщины, с пульсацией. "
                        + "Блок виден и через стекло и листву, форма берётся с самого блока.",
                Category.VISUAL);
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || !(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        VoxelShape shape = mc.world.getBlockState(pos).getOutlineShape(mc.world, pos);
        if (shape.isEmpty()) return;
        Box box = shape.getBoundingBox().offset(pos).expand(0.003);

        double t = (System.currentTimeMillis() % 4000L) / 4000.0;
        int base = switch (colorMode.getInt()) {
            case 2 -> Lines.hsv((float) t, 0.7f, 1.0f, 255);
            case 3 -> 0xFFFFFFFF;
            default -> Draw.ACCENT_TEXT;
        };
        int a = (int) (alpha.get() * 255 / 100);
        double f = fill.get() / 100.0 * (pulse.get() ? 0.6 + 0.4 * Math.sin(t * Math.PI * 8) : 1.0);
        WorldDraw.walls(false);
        if (f > 0.01) WorldDraw.fillBox(box, Lines.withAlpha(base, (int) (255 * f)));
        WorldDraw.outlineBox(box, Lines.withAlpha(base, a), thickness.get());
    }
}
