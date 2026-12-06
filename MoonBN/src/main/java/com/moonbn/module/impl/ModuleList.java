package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Список включённых функций в углу экрана. */
public class ModuleList extends Feature {
    private final BooleanSetting right = bool("right", "Справа", true);

    public ModuleList() {
        super("modulelist", "Module List",
                "Показывает на экране, какие функции сейчас включены.",
                Category.VISUAL);
        setEnabledSilently(true);
    }

    @Override
    public void onHud(DrawContext ctx) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;

        List<String> names = new ArrayList<>();
        for (Feature f : FeatureManager.all()) {
            if (f != this && f.isEnabled()) names.add(f.getName());
        }
        names.sort(Comparator.comparingInt((String s) -> -tr.getWidth(s)));

        int y = 4;
        for (String name : names) {
            int w = tr.getWidth(name);
            int x = right.get() ? ctx.getScaledWindowWidth() - w - 4 : 4;
            ctx.drawTextWithShadow(tr, name, x, y, 0xFF8AB4FF);
            y += 10;
        }
    }
}
