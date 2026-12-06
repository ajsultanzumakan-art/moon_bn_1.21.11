package com.moonbn.bind;

/** Предметы, которые можно выбрать в меню для бинда. Любой другой id можно вписать в config/moon_bn.json. */
public final class ItemPresets {
    private static final String[][] PRESETS = {
            {"minecraft:ender_pearl", "Эндер-жемчуг"},
            {"minecraft:golden_apple", "Золотое яблоко"},
            {"minecraft:enchanted_golden_apple", "Зачарованное зол. яблоко"},
            {"minecraft:chorus_fruit", "Плод хоруса"},
            {"minecraft:wind_charge", "Заряд ветра"},
            {"minecraft:firework_rocket", "Фейерверк"},
            {"minecraft:snowball", "Снежок"},
            {"minecraft:splash_potion", "Взрывное зелье"},
            {"minecraft:experience_bottle", "Пузырёк опыта"},
            {"minecraft:fishing_rod", "Удочка"}
    };

    public static final String DEFAULT = PRESETS[0][0];

    private ItemPresets() {}

    public static String nameOf(String id) {
        for (String[] preset : PRESETS) {
            if (preset[0].equals(id)) return preset[1];
        }
        return id;
    }

    /** Следующий (dir = 1) или предыдущий (dir = -1) предмет из списка. */
    public static String cycle(String id, int dir) {
        int index = -1;
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i][0].equals(id)) {
                index = i;
                break;
            }
        }
        int next = Math.floorMod(index + dir, PRESETS.length);
        return PRESETS[next][0];
    }
}
