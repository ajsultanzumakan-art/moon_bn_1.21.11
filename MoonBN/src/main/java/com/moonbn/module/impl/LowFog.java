package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;

/** Уменьшает туман (делает его ближе и слабее). */
public class LowFog extends Feature {
    public LowFog() {
        super("lowfog", "Low Fog",
                "Уменьшает туман: он становится ближе и слабее.",
                Category.VISUAL);
    }

    public static boolean active() {
        LowFog self = Combat.feature("lowfog", LowFog.class);
        return self != null && self.isEnabled();
    }
}
