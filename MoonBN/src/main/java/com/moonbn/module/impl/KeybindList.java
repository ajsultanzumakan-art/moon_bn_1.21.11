package com.moonbn.module.impl;

import com.moonbn.bind.BindManager;
import com.moonbn.bind.ItemBind;
import com.moonbn.bind.ItemPresets;
import com.moonbn.gui.Draw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;

import java.util.ArrayList;
import java.util.List;

/** Список назначенных клавиш: какая кнопка что делает. */
public class KeybindList extends Feature {
    private final NumberSetting offsetX = number("x", "Смещение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Смещение по вертикали", 150, 0, 600, 1);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public KeybindList() {
        super("keybinds", "Keybinds",
                "Показывает на экране, какая клавиша что делает (функции и предметы).",
                Category.VISUAL);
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

    private static String keyName(int key) {
        return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;
        MinecraftClient mc = MinecraftClient.getInstance();

        List<String> keys = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Feature f : FeatureManager.all()) {
            if (f.getKey() >= 0) {
                keys.add(keyName(f.getKey()));
                names.add(f.getName());
            }
        }
        for (ItemBind bind : BindManager.ITEM_BINDS) {
            if (bind.key >= 0) {
                keys.add(keyName(bind.key));
                names.add(ItemPresets.nameOf(bind.item));
            }
        }
        if (keys.isEmpty() && com.moonbn.gui.MenuScreen.isOpen()) {
            keys.add("J");
            names.add("Эндер-жемчуг");
        }
        if (keys.isEmpty()) return;

        int widest = 0;
        for (int i = 0; i < keys.size(); i++) {
            widest = Math.max(widest, 40 + mc.textRenderer.getWidth(names.get(i)));
        }
        int w = Math.max(110, widest + 16);
        int h = 23 + keys.size() * 13 + 3;
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Draw.rounded(ctx, x, y, w, h, 6, 0xD0121218);
        ctx.drawTextWithShadow(mc.textRenderer, "KeyBinds", x + 8, y + 7, 0xFFFFFFFF);
        ctx.fill(x + 8, y + 18, x + w - 8, y + 19, 0xFF2A2A38);

        int ry = y + 23;
        for (int i = 0; i < keys.size(); i++) {
            ctx.drawTextWithShadow(mc.textRenderer, keys.get(i), x + 8, ry, Draw.ACCENT_TEXT);
            ctx.drawTextWithShadow(mc.textRenderer, names.get(i), x + 40, ry, 0xFFFFFFFF);
            ry += 13;
        }

        bx = x;
        by = y;
        bw = w;
        bh = h;
        hasBounds = true;
    }
}
