package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;

/** Полностью убирает туман. */
public class NoFog extends Feature {
    public NoFog() {
        super("nofog", "No Fog",
                "Полностью убирает туман (в том числе на воде и в небе).",
                Category.VISUAL);
    }

    public static boolean active() {
        NoFog self = Combat.feature("nofog", NoFog.class);
        return self != null && self.isEnabled();
    }
}
