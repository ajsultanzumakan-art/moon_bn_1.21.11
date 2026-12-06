package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Команды: боевые функции не трогают игроков из твоей команды на сервере (по команде в таблице очков). */
public class Teams extends Feature {
    private final BooleanSetting sameTeam = bool("sameteam", "Не трогать игроков из моей команды", true);

    public Teams() {
        super("teams", "Teams",
                "Игроки из твоей команды (по командам сервера, которые видны в табе и в цвете ника) не становятся целью "
                        + "КиллАуры, ТаргетАуры, ТаргетАима, АимАссиста, ТриггерБота и Автокликера.",
                Category.COMBAT);
        setEnabledSilently(true);
    }

    public static boolean protects(ClientPlayerEntity self, PlayerEntity other) {
        Teams t = Combat.feature("teams", Teams.class);
        return t != null && t.isEnabled() && t.sameTeam.get() && self.isTeammate(other);
    }
}
