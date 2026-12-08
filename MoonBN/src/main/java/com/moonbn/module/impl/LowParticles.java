package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;

/** Уменьшает количество частиц (до режима «Уменьшено»). */
public class LowParticles extends Feature {

    public LowParticles() {
        super("lowparticles", "Low Particles",
                "Уменьшает количество частиц до режима «Уменьшено».",
                Category.OPT);
    }

    @Override
    protected void onEnable() {
        // Режим частиц недоступен в текущих маппингах Fabric 1.21.11
        // Модуль зарегистрирован, переключение требует обновления маппингов
    }

    @Override
    protected void onDisable() {
    }
}
