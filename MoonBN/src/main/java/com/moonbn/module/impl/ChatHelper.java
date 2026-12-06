package com.moonbn.module.impl;

import com.moonbn.hw.HwData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Помощник чата: звук при упоминании твоего ника, фильтр слов и защита от повторов одного сообщения. */
public class ChatHelper extends Feature {
    private final BooleanSetting mention = bool("mention", "Звук, когда в чате упомянули твой ник", true);
    private final BooleanSetting filter = bool("filter", "Скрывать сообщения с запрещёнными словами", true);
    private final BooleanSetting antiSpam = bool("antispam", "Скрывать одинаковые сообщения, повторяющиеся подряд", true);
    private final NumberSetting spamSeconds = number("spamseconds", "Сколько секунд повтор считается спамом", 10, 2, 120, 1);

    private static final Map<String, Long> RECENT = new HashMap<>();

    public ChatHelper() {
        super("chathelper", "Chat Helper",
                "Звук при упоминании твоего ника, скрытие сообщений с нежелательными словами "
                        + "(.чат фильтр добавить слово, .чат фильтр список) и скрытие одинаковых повторяющихся сообщений.",
                Category.MOVEMENT);
    }

    /** Подписка на входящие сообщения, вызывается один раз из MoonBn. */
    public static void register() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || allow(message.getString()));
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> allow(message.getString()));
    }

    private static boolean allow(String text) {
        if (!(FeatureManager.get("chathelper") instanceof ChatHelper self) || !self.isEnabled()) return true;
        String lower = text.toLowerCase(Locale.ROOT);

        if (self.filter.get()) {
            for (String word : HwData.CHAT_WORDS) {
                if (!word.isEmpty() && lower.contains(word.toLowerCase(Locale.ROOT))) return false;
            }
        }

        long now = System.currentTimeMillis();
        if (self.antiSpam.get() && lower.length() > 3) {
            Long previous = RECENT.get(lower);
            RECENT.put(lower, now);
            if (RECENT.size() > 200) RECENT.values().removeIf(t -> now - t > 120_000L);
            if (previous != null && now - previous < self.spamSeconds.getInt() * 1000L) return false;
        }

        if (self.mention.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            String me = mc.getSession().getUsername().toLowerCase(Locale.ROOT);
            if (lower.contains(me) && !lower.startsWith("<" + me + ">")) {
                mc.execute(() -> mc.getSoundManager().play(
                        PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2f)));
            }
        }
        return true;
    }
}
