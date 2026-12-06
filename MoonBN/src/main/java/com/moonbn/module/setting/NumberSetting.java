package com.moonbn.module.setting;

public class NumberSetting extends Setting {
    private double value;
    private final double min;
    private final double max;
    private final double step;
    private final double def;

    public NumberSetting(String id, String name, double value, double min, double max, double step) {
        super(id, name);
        this.min = min;
        this.max = max;
        this.step = step;
        this.def = value;
        set(value);
    }

    public double get() {
        return value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public void set(double v) {
        v = Math.round((v - min) / step) * step + min;
        v = Math.max(min, Math.min(max, v));
        this.value = Math.round(v * 1000.0) / 1000.0;
    }

    public void reset() {
        set(def);
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public boolean isInteger() {
        return step >= 1.0 && step == Math.floor(step);
    }
}
