package com.moonbn;

import com.moonbn.config.Config;
import com.moonbn.friends.FriendCommand;
import com.moonbn.map.WaypointCommand;
import com.moonbn.map.Waypoints;
import com.moonbn.gui.MenuScreen;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.hw.HwData;
import com.moonbn.module.impl.AutoAccept;
import com.moonbn.module.impl.ChatHelper;
import com.moonbn.module.impl.Combat;
import com.moonbn.module.impl.HwAutoBuy;
import com.moonbn.module.impl.HwInfo;
import com.moonbn.module.impl.HitParticles;
import com.moonbn.module.impl.Hitmarker;
import com.moonbn.module.impl.TargetHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public class MoonBn implements ClientModInitializer {
    public static final String NAME = "moon_bn";

    /** Клавиша открытия меню (видна в Настройки -> Управление -> moon_bn). */
    public static KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        FeatureManager.init();
        com.moonbn.gui.WorldDraw.register();
        KeyHandler.init();
        Config.load();
        Waypoints.load();
        HwData.load();
        com.moonbn.config.ExtraData.load();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.moon_bn.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(net.minecraft.util.Identifier.of("moon_bn", "main"))
        ));

        // Команда /moon открывает меню (удобно на телефоне, где нет правого Shift)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            FriendCommand.register(dispatcher);
            WaypointCommand.register(dispatcher);
            dispatcher.register(ClientCommandManager.literal("moon").executes(context -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    // Откладываем на следующий тик: после команды чат сам закрывается и сбил бы открытое меню
                    mc.send(() -> mc.setScreen(new com.moonbn.gui.GridMenuScreen()));
                    return 1;
            }));
        });

        AutoAccept.register();
        HwAutoBuy.register();
        ChatHelper.register();
        com.moonbn.module.impl.AutoGG.register();
        com.moonbn.account.AccountManager.load();
        com.moonbn.script.ScriptEngine.register();

        // Команды с точкой в чате: .кфг КОД, .меню (на сервер не уходят)
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !ChatCommands.handle(message));

        // Сообщение при входе в мир: признак того, что мод загрузился
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
            HwInfo.resetSession();
            com.moonbn.module.impl.SessionStats.reset();
            com.moonbn.module.impl.TotemCounter.reset();
            com.moonbn.module.impl.ComboCounter.reset();
            com.moonbn.module.impl.KillCounter.reset();
            com.moonbn.config.History.onJoin();
            com.moonbn.module.impl.ConfigAuto.onJoin();
            com.moonbn.script.ScriptEngine.onJoin();
            com.moonbn.module.impl.AutoCommand.onJoin();
            if (client.player == null) return;
            client.player.sendMessage(Text.literal("moon_bn загружен. Меню: команда /moon или клавиша «"
                    + menuKey.getBoundKeyLocalizedText().getString() + "»").formatted(Formatting.AQUA), false);
        }));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new com.moonbn.gui.GridMenuScreen());
                }
            }

            com.moonbn.module.impl.Clicks.tick(client);
            com.moonbn.script.ScriptEngine.tick(client);
            com.moonbn.module.impl.SessionStats.tick(client);
            if (client.player == null || client.world == null) return;
            Combat.tickHolds(client);
            for (Feature f : FeatureManager.all()) {
                if (f.isEnabled()) f.onTick(client);
            }
        });

        // Кнопка меню Moon BN в главном меню и в меню паузы: настройки доступны без входа в мир
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof net.minecraft.client.gui.screen.TitleScreen
                    || screen instanceof net.minecraft.client.gui.screen.GameMenuScreen) {
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(
                        net.minecraft.client.gui.widget.ButtonWidget.builder(Text.literal("Moon BN"),
                                button -> client.setScreen(new com.moonbn.gui.GridMenuScreen()))
                                .dimensions(6, 6, 80, 20).build());
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(
                        net.minecraft.client.gui.widget.ButtonWidget.builder(Text.literal("Аккаунты"),
                                button -> client.setScreen(new com.moonbn.gui.AccountScreen(screen)))
                                .dimensions(6, 28, 80, 20).build());
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            for (Feature f : FeatureManager.all()) {
                if (f.isEnabled()) f.onHud(context);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> com.moonbn.config.History.finish());

        // Любой удар игрока (руками или КиллАурой) запоминается для Таргет худа
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                TargetHud.setTarget(living);
                com.moonbn.module.impl.SessionStats.onHit();
                HitParticles.onAttack(living);
                Combat.afterAttack(living);
                Hitmarker.onAttack();
                com.moonbn.module.impl.ComboCounter.onHit();
                com.moonbn.module.impl.HitRange.onHit(living);
                com.moonbn.module.impl.KillCounter.watch(living);
            }
            return ActionResult.PASS;
        });
    }
}
