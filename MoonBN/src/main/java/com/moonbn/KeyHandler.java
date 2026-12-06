package com.moonbn;

import com.moonbn.bind.BindManager;
import com.moonbn.bind.ItemBind;
import com.moonbn.bind.ItemUse;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;

/** Обработка нажатий: бинды функций и бинды предметов (меню открывается отдельной клавишей, см. MoonBn). */
public final class KeyHandler {
    private KeyHandler() {}

    private static final java.util.Set<Integer> HELD = new java.util.HashSet<>();

    public static void init() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(KeyHandler::poll);
    }

    /** Опрос клавиш раз в тик (в 1.21.11 перехват через Keyboard-миксин отключён ради совместимости). */
    private static void poll(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.currentScreen != null) {
            HELD.clear();
            return;
        }
        java.util.Set<Integer> keys = new java.util.HashSet<>();
        for (Feature f : FeatureManager.all()) if (f.getKey() > 0) keys.add(f.getKey());
        for (ItemBind bind : BindManager.ITEM_BINDS) if (bind.key > 0) keys.add(bind.key);
        long handle = mc.getWindow().getHandle();
        for (int key : keys) {
            if (key < 0 || key > GLFW.GLFW_KEY_LAST) continue;
            boolean down = GLFW.glfwGetKey(handle, key) == GLFW.GLFW_PRESS;
            if (down) {
                if (HELD.add(key)) press(mc, key);
            } else {
                HELD.remove(key);
            }
        }
    }

    private static void press(MinecraftClient mc, int key) {
        for (Feature f : FeatureManager.all()) {
            if (f.getKey() == key) {
                if (f.hasCustomBind()) {
                    f.onBindPressed(mc);
                } else {
                    f.toggle();
                    notifyToggle(mc, f);
                }
            }
        }

        for (ItemBind bind : new ArrayList<>(BindManager.ITEM_BINDS)) {
            if (bind.key == key) {
                ItemUse.use(mc, bind.item);
            }
        }
    }

    private static void notifyToggle(MinecraftClient mc, Feature f) {
        if (mc.player == null) return;
        // Если включены уведомления, плашка уже показана, дублировать в чат не нужно
        Feature notifications = FeatureManager.get("notifications");
        if (notifications != null && notifications.isEnabled()) return;
        boolean on = f.isEnabled();
        mc.player.sendMessage(
                Text.literal("moon_bn > ").formatted(Formatting.AQUA)
                        .append(Text.literal(f.getName() + (on ? " включён" : " выключен"))
                                .formatted(on ? Formatting.GREEN : Formatting.RED)),
                true);
    }
}
