package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;

/** Без тряски: убирает наклон камеры, когда тебе наносят урон. */
public class NoHurtCam extends Feature {
    public NoHurtCam() {
        super("nohurtcam", "No Hurt Cam",
                "Убирает наклон и тряску камеры, когда тебе наносят урон. Красная вспышка при этом остаётся.",
                Category.VISUAL);
    }

    public static boolean active() {
        NoHurtCam self = Combat.feature("nohurtcam", NoHurtCam.class);
        return self != null && self.isEnabled();
    }
}
