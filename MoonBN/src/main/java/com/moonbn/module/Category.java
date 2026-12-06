package com.moonbn.module;

public enum Category {
    COMBAT("Бой"),
    MOVEMENT("Движение"),
    VISUAL("Визуал"),
    PVE("ПвЕ"),
    COMBAT_HUD("Combat HUD"),
    HW("ХВ Хелпер"),
    SILENT("Silent Aim"),
    OPT("Оптимизация");

    private final String title;

    Category(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
