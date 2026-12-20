package com.moonbn.module;

import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.ColorSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.Setting;
import com.moonbn.module.setting.StringSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Базовый класс функции (модуля). */
public abstract class Feature {
    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting> settings = new ArrayList<>();
    private int key = -1;
    private boolean enabled;

    protected Feature(String id, String name, String description, Category category) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected ColorSetting color(String id, String name, int def) {
        ColorSetting s = new ColorSetting(id, name, def);
        settings.add(s);
        return s;
    }

    protected BooleanSetting bool(String id, String name, boolean def) {
        BooleanSetting s = new BooleanSetting(id, name, def);
        settings.add(s);
        return s;
    }

    protected NumberSetting number(String id, String name, double def, double min, double max, double step) {
        NumberSetting s = new NumberSetting(id, name, def, min, max, step);
        settings.add(s);
        return s;
    }

    protected StringSetting str(String id, String name, String def) {
        StringSetting s = new StringSetting(id, name, def);
        settings.add(s);
        return s;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public List<Setting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    /** Возвращает настройки функции к значениям по умолчанию. */
    public void resetSettings() {
        for (Setting s : settings) {
            if (s instanceof BooleanSetting b) b.reset();
            else if (s instanceof NumberSetting n) n.reset();
        }
    }

    public int getKey() {
        return key;
    }

    public void setKey(int key) {
        this.key = key;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        if (enabled) onEnable(); else onDisable();
        com.moonbn.module.impl.Notifications.push(this, enabled);
    }

    /** Меняет состояние без вызова onEnable/onDisable (для загрузки конфига). */
    public void setEnabledSilently(boolean value) {
        enabled = value;
    }

    /** true, если клавиша функции делает не переключение, а своё действие (см. onBindPressed). */
    public boolean hasCustomBind() {
        return false;
    }

    /** Действие по нажатию клавиши, если hasCustomBind() == true. */
    public void onBindPressed(MinecraftClient client) {}

    /** Можно ли перетаскивать этот элемент HUD в режиме перемещения. */
    public boolean isMovable() {
        return false;
    }

    /** Прямоугольник элемента на экране {x, y, ширина, высота} по последней отрисовке или null. */
    public int[] getHudBounds() {
        return null;
    }

    /** Сдвигает элемент HUD на экране. */
    public void moveBy(int dx, int dy) {}

    protected void onEnable() {}

    protected void onDisable() {}

    /** Каждый клиентский тик, пока функция включена и игрок в мире. */
    public void onTick(MinecraftClient client) {}

    /** Отрисовка в 3D-мире: см. WorldDraw (линии, грани, кольца). Вызывается каждый кадр, пока функция включена. */
    public void onWorld() {}

    /** Отрисовка поверх игрового экрана (HUD). */
    public void onHud(DrawContext context) {}
}
