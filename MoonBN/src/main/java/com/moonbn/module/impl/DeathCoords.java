package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Запоминает место смерти и пишет координаты тебе в чат, чтобы вернуться за вещами. */
public class DeathCoords extends Feature {
    private boolean dead;
    private static String last = "";

    public DeathCoords() {
        super("deathcoords", "Death Coords",
                "Когда ты умираешь, пишет тебе в чат координаты и измерение. Повторить: .смерть",
                Category.MOVEMENT);
    }

    public static String last() {
        return last;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        boolean now = mc.player.isDead() || mc.player.getHealth() <= 0.0f;
        if (now && !dead) {
            last = (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ()
                    + " (" + mc.world.getRegistryKey().getValue().getPath() + ")";
            mc.player.sendMessage(Text.literal("moon_bn > Ты умер: " + last).formatted(Formatting.RED), false);
        }
        dead = now;
    }
}
