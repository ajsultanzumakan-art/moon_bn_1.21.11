package com.moonbn.map;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.List;

/** Команда /moonwp add [имя] | remove имя | list | clear. Метка ставится в точке, где ты стоишь. */
public final class WaypointCommand {
    private WaypointCommand() {}

    private static int add(FabricClientCommandSource source, String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return 0;
        Waypoints.Waypoint w = Waypoints.add(name, (int) Math.floor(mc.player.getX()),
                (int) Math.floor(mc.player.getY()), (int) Math.floor(mc.player.getZ()));
        source.sendFeedback(Text.literal("moon_bn > метка «" + w.name + "» поставлена: " + w.x + " " + w.y + " " + w.z));
        return 1;
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("moonwp")
                .then(ClientCommandManager.literal("add")
                        .executes(context -> add(context.getSource(), null))
                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                .executes(context -> add(context.getSource(), StringArgumentType.getString(context, "name")))))
                .then(ClientCommandManager.literal("remove")
                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                .executes(context -> {
                                    String name = StringArgumentType.getString(context, "name");
                                    boolean ok = Waypoints.removeByName(name);
                                    context.getSource().sendFeedback(Text.literal(
                                            "moon_bn > " + (ok ? "метка удалена: " : "нет такой метки: ") + name));
                                    return ok ? 1 : 0;
                                })))
                .then(ClientCommandManager.literal("list")
                        .executes(context -> {
                            List<Waypoints.Waypoint> list = Waypoints.here();
                            if (list.isEmpty()) {
                                context.getSource().sendFeedback(Text.literal("moon_bn > меток здесь нет"));
                            }
                            for (Waypoints.Waypoint w : list) {
                                context.getSource().sendFeedback(Text.literal(
                                        "moon_bn > " + w.name + ": " + w.x + " " + w.y + " " + w.z));
                            }
                            return 1;
                        }))
                .then(ClientCommandManager.literal("clear")
                        .executes(context -> {
                            Waypoints.clearHere();
                            context.getSource().sendFeedback(Text.literal("moon_bn > метки здесь удалены"));
                            return 1;
                        })));
    }
}
