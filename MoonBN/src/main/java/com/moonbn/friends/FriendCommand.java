package com.moonbn.friends;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.moonbn.config.Config;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

import java.util.List;

/** Команда /moonfriend add|remove|list. */
public final class FriendCommand {
    private FriendCommand() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("moonfriend")
                .then(ClientCommandManager.literal("add")
                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                .executes(context -> {
                                    String name = StringArgumentType.getString(context, "name");
                                    FriendManager.add(name);
                                    Config.save();
                                    context.getSource().sendFeedback(Text.literal("moon_bn > друг добавлен: " + name));
                                    return 1;
                                })))
                .then(ClientCommandManager.literal("remove")
                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                .executes(context -> {
                                    String name = StringArgumentType.getString(context, "name");
                                    FriendManager.remove(name);
                                    Config.save();
                                    context.getSource().sendFeedback(Text.literal("moon_bn > друг удалён: " + name));
                                    return 1;
                                })))
                .then(ClientCommandManager.literal("list")
                        .executes(context -> {
                            List<String> names = FriendManager.all();
                            String text = names.isEmpty() ? "список друзей пуст" : "друзья: " + String.join(", ", names);
                            context.getSource().sendFeedback(Text.literal("moon_bn > " + text));
                            return 1;
                        })));
    }
}
