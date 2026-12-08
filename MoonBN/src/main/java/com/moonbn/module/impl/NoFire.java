package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;

/** Полностью убирает огонь на экране (когда горишь). */
public class NoFire extends Feature {
    public NoFire() {
        super("nofire", "No Fire",
                "Полностью убирает огонь на экране, когда вы горите.",
                Category.VISUAL);
    }

    public static boolean hides() {
        NoFire self = Combat.feature("nofire", NoFire.class);
        return self != null && self.isEnabled();
    }
}
