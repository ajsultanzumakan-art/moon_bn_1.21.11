package com.moonbn.module.setting;

/** Строковая настройка. */
public class StringSetting extends Setting {
    private String value;
    private final String def;

    public StringSetting(String id, String name, String value) {
        super(id, name);
        this.value = value;
        this.def = value;
    }

    public String get() {
        return value;
    }

    public void set(String value) {
        this.value = value;
    }

    public void reset() {
        value = def;
    }
}
