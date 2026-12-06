package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;

import java.util.regex.Pattern;

/** Анти-бот: отсеивает «игроков», которые на самом деле декорации или NPC сервера. */
public class AntiBot extends Feature {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private final BooleanSetting validName = bool("name", "Считать ботом ник с недопустимыми символами", true);
    private final BooleanSetting inTab = bool("tab", "Считать ботом того, кого нет в списке игроков (таб)", false);
    private final BooleanSetting zeroPing = bool("ping", "Считать ботом игрока с пингом 0", false);
    private final NumberSetting minAge = number("age", "Не трогать тех, кто появился меньше (тики) назад", 0, 0, 100, 5);

    public AntiBot() {
        super("antibot", "Anti Bot",
                "Боевые функции не бьют NPC и фальшивых игроков. Признаки: недопустимые символы в нике, отсутствие в списке "
                        + "игроков, пинг 0, слишком недавнее появление. Каждый признак включается отдельно. "
                        + "Если сервер скрывает таб, признак «нет в табе» не включай.",
                Category.COMBAT);
    }

    public static boolean isBot(PlayerEntity other) {
        AntiBot self = Combat.feature("antibot", AntiBot.class);
        if (self == null || !self.isEnabled()) return false;

        if (self.validName.get() && !VALID_NAME.matcher(other.getName().getString()).matches()) return true;
        if (self.minAge.getInt() > 0 && other.age < self.minAge.getInt()) return true;

        if (self.inTab.get() || self.zeroPing.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            PlayerListEntry entry = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(other.getUuid());
            if (self.inTab.get() && entry == null) return true;
            if (self.zeroPing.get() && entry != null && entry.getLatency() == 0) return true;
        }
        return false;
    }
}
