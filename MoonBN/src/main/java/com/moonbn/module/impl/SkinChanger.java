package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.hw.HwData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Смена скина: показывает на тебе, на друзьях или на всех скин и плащ другого игрока, который сейчас есть в списке
 * игроков (таб). Меняется только твоё отображение, сервер и другие игроки ничего не замечают.
 * Команды: .скин Ник, .скин друзья Ник, .скин сброс.
 */
public class SkinChanger extends Feature {
    private static final Map<String, Object> CACHE = new HashMap<>();
    private static long cachedAt;

    private final BooleanSetting me = bool("me", "Менять мой скин", true);
    private final BooleanSetting friends = bool("friends", "Менять скин друзьям (ник: .скин друзья Ник)", true);
    private final BooleanSetting others = bool("others", "Менять скин остальным игрокам", false);

    public SkinChanger() {
        super("skinchanger", "Skin Changer",
                "Показывает на тебе скин и плащ выбранного игрока из списка игроков (таб): .скин Ник. Для друзей свой "
                        + "скин: .скин друзья Ник. Сброс: .скин сброс. Можно применить и ко всем остальным. Видишь только ты. "
                        + "Игрок, чей скин берётся, должен быть сейчас на сервере.",
                Category.VISUAL);
    }

    /** Вызывается из миксина: возвращает подменённые текстуры (объект SkinTextures) или null, если менять не надо. */
    public static Object replace(AbstractClientPlayerEntity player) {
        SkinChanger self = Combat.feature("skinchanger", SkinChanger.class);
        if (self == null || !self.isEnabled()) return null;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler() == null) return null;

        String name;
        if (player == mc.player) {
            if (!self.me.get()) return null;
            name = HwData.skinName;
        } else if (FriendManager.isFriend(player.getName().getString())) {
            if (!self.friends.get()) return null;
            name = HwData.friendSkin == null || HwData.friendSkin.isEmpty() ? HwData.skinName : HwData.friendSkin;
        } else {
            if (!self.others.get()) return null;
            name = HwData.skinName;
        }
        if (name == null || name.isEmpty()) return null;
        return lookup(mc, name);
    }

    private static Object lookup(MinecraftClient mc, String name) {
        long now = System.currentTimeMillis();
        if (now - cachedAt > 1000) {
            CACHE.clear();
            cachedAt = now;
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (CACHE.containsKey(key)) return CACHE.get(key);
        Object found = null;
        for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
            if (entry.getProfile().name().equalsIgnoreCase(name)) {
                found = entry.getSkinTextures();
                break;
            }
        }
        CACHE.put(key, found);
        return found;
    }
}
