package com.moonbn;

/** Мост для скриптов: выполнить команду Moon BN с точкой. */
public final class ChatCommandsBridge {
    private ChatCommandsBridge() {}

    public static boolean run(String command) {
        return ChatCommands.handle(command.startsWith(".") ? command : "." + command);
    }
}
