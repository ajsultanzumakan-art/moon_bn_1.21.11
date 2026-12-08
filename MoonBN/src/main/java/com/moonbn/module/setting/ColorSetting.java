package com.moonbn.module.setting;

import net.fabricmc.api.Environment;

/** Цветовая настройка. */
@Environment(Environment.CLIENT)
public class ColorSetting extends Setting {
    private int color;

    public ColorSetting(String id, String name, int def) {
        super(id, name);
        this.color = def;
    }

    public int get() {
        return color;
    }

    public void set(int color) {
        this.color = color;
    }

    public void reset() {
        color = 0xFF000000; // по умолчанию чёрный
    }
}