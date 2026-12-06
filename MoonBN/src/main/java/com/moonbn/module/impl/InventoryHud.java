package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

/** Инвентарь на экране: сетка предметов, число свободных слотов и количество предмета в руке. */
public class InventoryHud extends Feature {
    private final BooleanSetting hotbar = bool("hotbar", "Показывать и хотбар", false);
    private final BooleanSetting held = bool("held", "Показывать, сколько предметов из руки в инвентаре", true);
    private final NumberSetting offsetX = number("x", "Положение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Положение по вертикали", 250, 0, 600, 1);
    private final NumberSetting scale = number("scale", "Размер (в процентах)", 100, 50, 200, 10);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (в процентах)", 85, 10, 100, 5);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public InventoryHud() {
        super("inventoryhud", "Inventory HUD",
                "Показывает содержимое инвентаря прямо на экране, число свободных слотов и сколько штук "
                        + "предмета из руки у тебя есть. Двигается во вкладке «Перемещение».",
                Category.HW);
    }

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return hasBounds ? new int[]{bx, by, bw, bh} : null;
    }

    @Override
    public void moveBy(int dx, int dy) {
        offsetX.set(offsetX.get() + dx);
        offsetY.set(offsetY.get() + dy);
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) return;

        PlayerInventory inv = player.getInventory();
        int free = 0;
        for (int i = 0; i < 36; i++) {
            if (inv.getStack(i).isEmpty()) free++;
        }

        ItemStack inHand = player.getMainHandStack();
        int heldTotal = 0;
        if (!inHand.isEmpty()) {
            for (int i = 0; i < 36; i++) {
                ItemStack st = inv.getStack(i);
                if (st.isOf(inHand.getItem())) heldTotal += st.getCount();
            }
        }
        boolean showHeld = held.get() && !inHand.isEmpty();

        TextRenderer tr = mc.textRenderer;
        int rows = hotbar.get() ? 4 : 3;
        int w = 9 * 18 + 12;
        int h = 22 + rows * 18 + (showHeld ? 14 : 0) + 4;
        float s = (float) (scale.get() / 100.0);
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Hw.begin(ctx, x, y, s);
        Draw.rounded(ctx, 0, 0, w, h, 6, Hw.background(opacity.getInt()));
        Draw.rounded(ctx, 0, 4, 2, h - 8, 1, Draw.ACCENT);
        String title = "Инвентарь, свободно " + free + "/36";
        ctx.drawTextWithShadow(tr, title, 8, 6, free <= 2 ? 0xFFFF7A59 : Draw.ACCENT_TEXT);
        ctx.fill(8, 17, w - 8, 18, 0xFF2A2140);

        // основной инвентарь: слоты 9..35, затем по желанию хотбар 0..8
        int gy = 22;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < 9; col++) {
                int slot = row < 3 ? 9 + row * 9 + col : col;
                int ix = 6 + col * 18;
                ctx.fill(ix, gy, ix + 17, gy + 17, 0x40201830);
                ItemStack stack = inv.getStack(slot);
                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, ix + 1, gy + 1);
                    ctx.drawStackOverlay(tr, stack, ix + 1, gy + 1);
                }
            }
            gy += 18;
        }
        if (showHeld) {
            ctx.drawTextWithShadow(tr, inHand.getName().getString() + ": всего " + heldTotal, 8, gy + 3, 0xFFE8E4F5);
        }
        Hw.end(ctx);

        bx = x;
        by = y;
        bw = Math.round(w * s);
        bh = Math.round(h * s);
        hasBounds = true;
    }
}
