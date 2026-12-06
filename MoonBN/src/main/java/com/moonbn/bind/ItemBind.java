package com.moonbn.bind;

/** Бинд: клавиша -> использовать предмет. */
public class ItemBind {
    /** Код клавиши GLFW, -1 если не назначена. */
    public int key;
    /** Идентификатор предмета, например minecraft:ender_pearl. */
    public String item;

    public ItemBind(int key, String item) {
        this.key = key;
        this.item = item;
    }
}
