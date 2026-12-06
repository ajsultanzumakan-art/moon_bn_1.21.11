package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** Цвет оформления меню и худов. */
public class Theme extends Feature {
    private final NumberSetting color = number("color",
            "Цвет (1 фиолетовый, 2 синий, 3 голубой, 4 зелёный, 5 розовый, 6 красный, 7 оранжевый, 8 жёлтый, 9 бирюзовый, 10 лаймовый, 11 индиго, 12 графитовый)",
            1, 1, Draw.THEMES.length, 1);

    public Theme() {
        super("theme", "Theme",
                "Цвет меню и худов. Выбери число от 1 до 8: фиолетовый, синий, голубой, зелёный, розовый, красный, оранжевый, жёлтый.",
                Category.VISUAL);
        setEnabledSilently(true);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        Draw.setTheme(color.getInt());
    }

    @Override
    protected void onDisable() {
        Draw.setTheme(1);
    }
}
