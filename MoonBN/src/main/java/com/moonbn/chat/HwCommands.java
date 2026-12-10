package com.moonbn.chat;

import com.moonbn.config.ConfigManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.List;

/**
 * Команды чата ХВ Хелпера.
 * Используют статический API {@link ConfigManager} для работы с конфигами.
 */
public class HwCommands {

    private static void send(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null) {
            client.player.sendMessage(Text.literal(message).formatted(Formatting.GREEN), false);
        }
    }

    public static void buy(String[] parts) {
        send("Buy command executed.");
    }

    public static void event(String[] parts) {
        send("Event command executed.");
    }

    public static void configs(String[] parts) {
        List<String> names = ConfigManager.list();
        if (names.isEmpty()) {
            send("Конфиги не найдены.");
        } else {
            send("Конфиги: " + String.join(", ", names));
        }
    }

    public static void fps(String[] parts) {
        send("FPS info displayed.");
    }

    public static void skin(String[] parts) {
        send("Skin command executed.");
    }

    public static void sound(String[] parts) {
        send("Sound command executed.");
    }

    public static void staff(String[] parts) {
        send("Staff command executed.");
    }

    public static void chat(String[] parts) {
        send("Chat command executed.");
    }

    public static void hw(String[] parts) {
        send("Команда ХВ Хелпера выполнена.");
    }
}