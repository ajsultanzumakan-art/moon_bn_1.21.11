package com.moonbn.chat;

import com.moonbn.config.ConfigManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.Arrays;

public class HwCommands {

    private static void send(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null) {
            client.player.sendMessage(Text.literal(message).formatted(Formatting.GREEN), false);
        }
    }

    public static void buy(String[] parts) {
        // Логика покупки
        send("Buy command executed.");
    }

    public static void event(String[] parts) {
        // Логика события
        send("Event command executed.");
    }

    public static void configs(String[] parts) {
        // Использование существующего метода ConfigManager
        ConfigManager cm = new ConfigManager(null); // Предполагая, что Path можно получить из контекста
        cm.listConfigs();
        send("Config listing initiated.");
    }

    public static void fps(String[] parts) {
        // Логика FPS
        send("FPS info displayed.");
    }

    public static void skin(String[] parts) {
        // Логика скина
        send("Skin command executed.");
    }

    public static void sound(String[] parts) {
        // Логика звука
        send("Sound command executed.");
    }

    public static void staff(String[] parts) {
        // Логика staff
        send("Staff command executed.");
    }

    public static void chat(String[] parts) {
        // Логика чата
        send("Chat command executed.");
    }

    public static void hw(String[] parts) {
        // Вызов исправлен на существующий метод
        ConfigManager cm = new ConfigManager(null);
        cm.cleanConfig(); 
        send("Config cleaned.");
    }
}