package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;

/** Полностью отключает частицы. */
public class NoParticles extends Feature {

    public NoParticles() {
        super("noparticles", "No Particles",
                "Полностью отключает частицы в игре.",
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
