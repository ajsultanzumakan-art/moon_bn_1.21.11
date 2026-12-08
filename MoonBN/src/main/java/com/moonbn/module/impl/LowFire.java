package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;

/** Заменяет огонь на экране лёгким полупрозрачным красным оттенком (менее заметный). */
public class LowFire extends Feature {
    public LowFire() {
        super("lowfire", "Low Fire",
                "Заменяет огонь на экране лёгким полупрозрачным красным оттенком.",
                Category.VISUAL);
    }

    public static boolean active() {
        LowFire self = Combat.feature("lowfire", LowFire.class);
        return self != null && self.isEnabled();
    }
}
