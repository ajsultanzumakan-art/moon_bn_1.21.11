package com.moonbn.module.setting;

public class BooleanSetting extends Setting {
    private boolean value;
    private final boolean def;

    public BooleanSetting(String id, String name, boolean value) {
        super(id, name);
        this.value = value;
        this.def = value;
    }

    public boolean get() {
        return value;
    }

    public void set(boolean value) {
        this.value = value;
    }

    public void reset() {
        value = def;
    }

    public void toggle() {
        value = !value;
    }
}
