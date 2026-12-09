package com.moonbn.gui;

import com.moonbn.config.Config;
import com.moonbn.gui.DrawContext;
import com.moonbn.gui.ModuleList;
import com.moonbn.gui.SearchInput;
import com.moonbn.gui.TextField;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.gui.screen.Screen;

public class MenuScreen extends Screen {
    private final Config config;

    public MenuScreen(Config config) {
        super(Text.literal("Moon BN Menu"));
        this.config = config;
    }

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return new int[]{0, 0, 300, 300};
    }

    @Override
    public void moveBy(int dx, int dy) {
        // Логика перемещения
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.drawText(Text.literal("MenuScreen Rendering"), 10, 10, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            MinecraftClient.getInstance().setScreen(null);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean isOpen() {
        return MinecraftClient.getInstance().currentScreen instanceof MenuScreen;
    }
}