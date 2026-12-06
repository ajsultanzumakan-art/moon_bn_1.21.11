package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Locale;

/** АвтоПринятие: сам принимает запросы на телепорт (/tpaccept), по умолчанию только от друзей. */
public class AutoAccept extends Feature {
    private final BooleanSetting onlyFriends = bool("friends", "Только от друзей", true);

    public AutoAccept() {
        super("autoaccept", "Auto Accept",
                "Когда приходит запрос на телепорт, сам отправляет /tpaccept. По умолчанию только от друзей. "
                        + "Реагирует на сообщения вида «просит телепортироваться к вам» и «wants to teleport to you».",
                Category.MOVEMENT);
    }

    /** Подписка на входящие сообщения, вызывается один раз из MoonBn. */
    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            Feature feature = FeatureManager.get("autoaccept");
            if (feature instanceof AutoAccept self && self.isEnabled()) self.onMessage(message.getString());
        });
    }

    private void onMessage(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        boolean request = lower.contains("телепортироваться к вам") || lower.contains("wants to teleport to you")
                || lower.contains("tpaccept") || lower.contains("запрос на телепорт");
        if (!request) return;

        if (onlyFriends.get()) {
            boolean fromFriend = false;
            for (String friend : FriendManager.all()) {
                if (lower.contains(friend.toLowerCase(Locale.ROOT))) {
                    fromFriend = true;
                    break;
                }
            }
            if (!fromFriend) return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.networkHandler.sendChatCommand("tpaccept");
        });
    }
}
