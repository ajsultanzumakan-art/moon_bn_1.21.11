package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Информация о блоке под прицелом: название, координаты, прочность, уровень света и биом. */
public class BlockInfo extends Feature {
    private final NumberSetting x = number("x", "Положение по горизонтали", 6, 0, 2000, 1);
    private final NumberSetting y = number("y", "Положение по вертикали", 300, 0, 1200, 1);
    private final NumberSetting scale = number("scale", "Размер", 1.0, 0.6, 2.5, 0.1);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (процентов)", 70, 0, 100, 5);

    private int bx, by, bw, bh;
    private boolean has;

    public BlockInfo() {
        super("blockinfo", "Block Info",
                "Показывает блок, на который смотришь: название, координаты, прочность, свет и биом. Перетаскивается во вкладке «Перемещение».",
                Category.VISUAL);
    }

    @Override public boolean isMovable() { return true; }
    @Override public int[] getHudBounds() { return has ? new int[]{bx, by, bw, bh} : null; }
    @Override public void moveBy(int dx, int dy) { x.set(x.get() + dx); y.set(y.get() + dy); }

    @Override
    public void onHud(DrawContext ctx) {
        has = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || !(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.world.getBlockState(pos);
        List<String> rows = new ArrayList<>();
        rows.add(state.getBlock().getName().getString());
        rows.add(pos.getX() + " " + pos.getY() + " " + pos.getZ());
        float hardness = state.getHardness(mc.world, pos);
        rows.add("Прочность: " + (hardness < 0 ? "не ломается" : String.format("%.1f", hardness)));
        rows.add("Свет: " + mc.world.getLightLevel(pos.offset(hit.getSide())));
        mc.world.getBiome(pos).getKey().ifPresent(k -> rows.add("Биом: " + k.getValue().getPath().replace('_', ' ')));
        int w = 0;
        for (String r : rows) w = Math.max(w, mc.textRenderer.getWidth(r));
        w += 14;
        int h = rows.size() * 11 + 8;
        float s = (float) scale.get();
        Hw.begin(ctx, x.getInt(), y.getInt(), s);
        Draw.rounded(ctx, 0, 0, w, h, 5, Hw.background(opacity.getInt()));
        for (int i = 0; i < rows.size(); i++) ctx.drawTextWithShadow(mc.textRenderer, rows.get(i), 7, 5 + i * 11, i == 0 ? Draw.ACCENT_TEXT : 0xFFFFFFFF);
        Hw.end(ctx);
        bx = x.getInt(); by = y.getInt(); bw = (int) (w * s); bh = (int) (h * s);
        has = true;
    }
}
