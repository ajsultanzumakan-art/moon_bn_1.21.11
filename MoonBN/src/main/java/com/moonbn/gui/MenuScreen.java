package com.moonbn.gui;

import com.moonbn.config.Config;
import com.moonbn.gui.DrawContext;
import com.moonbn.gui.Menu;
import com.moonbn.gui.ModuleList;
import com.moonbn.gui.SearchInput;
import com.moonbn.gui.TextField;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Menu {

    public MenuScreen(Config config) {
        super(config);
    }

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return new int[]{0, 0, 300, 300}; // Примерные границы
    }

    @Override
    public void moveBy(int dx, int dy) {
        // Логика перемещения
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Логика рендеринга
        context.drawText(Text.literal("MenuScreen Rendering"), 10, 10, 0xFFFFFF);
    }
}