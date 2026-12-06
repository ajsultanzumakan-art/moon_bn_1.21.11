package com.moonbn.module.impl;

import com.moonbn.config.Config;
import com.moonbn.friends.FriendManager;
import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Друзья: КиллАура их не бьёт, рядом стоящие друзья показываются списком. */
public class Friends extends Feature {
    private final BooleanSetting protect = bool("protect", "Не бить друзей", true);
    private final BooleanSetting showList = bool("list", "Показывать друзей рядом", true);
    private final NumberSetting offsetX = number("x", "Смещение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Смещение по вертикали", 120, 0, 600, 1);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public Friends() {
        super("friends", "Friends",
                "Друзья не попадают под КиллАуру. Добавить: назначь клавишу, наведи прицел на игрока и нажми её, "
                        + "или команда /moonfriend add ник. Список во вкладке «Друзья».",
                Category.COMBAT);
        setEnabledSilently(true);
    }

    /** Защищён ли этот игрок от КиллАуры. */
    public static boolean protects(PlayerEntity player) {
        Feature feature = FeatureManager.get("friends");
        return feature instanceof Friends friends
                && friends.isEnabled()
                && friends.protect.get()
                && FriendManager.isFriend(player.getName().getString());
    }

    // Клавиша этой функции не включает/выключает её, а добавляет в друзья игрока под прицелом
    @Override
    public boolean hasCustomBind() {
        return true;
    }

    @Override
    public void onBindPressed(MinecraftClient mc) {
        ClientPlayerEntity self = mc.player;
        if (self == null) return;

        Entity looked = mc.targetedEntity;
        if (!(looked instanceof PlayerEntity other) || other == self) {
            self.sendMessage(Text.literal("moon_bn > Наведи прицел на игрока и нажми клавишу")
                    .formatted(Formatting.RED), true);
            return;
        }

        String name = other.getName().getString();
        boolean nowFriend = FriendManager.toggle(name);
        Config.save();
        self.sendMessage(Text.literal("moon_bn > " + (nowFriend ? "Друг добавлен: " : "Друг удалён: ") + name)
                .formatted(nowFriend ? Formatting.GREEN : Formatting.YELLOW), true);
    }

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return hasBounds ? new int[]{bx, by, bw, bh} : null;
    }

    @Override
    public void moveBy(int dx, int dy) {
        offsetX.set(offsetX.get() + dx);
        offsetY.set(offsetY.get() + dy);
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;
        if (!showList.get()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        List<String> names = new ArrayList<>();
        List<String> distances = new ArrayList<>();
        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == mc.player) continue;
            String name = other.getName().getString();
            if (FriendManager.isFriend(name)) {
                names.add(name);
                distances.add(String.format(Locale.ROOT, "%.0f м", mc.player.distanceTo(other)));
            }
        }

        // Пока открыто меню и друзей рядом нет, показываем образец, чтобы панель можно было двигать
        if (names.isEmpty() && MenuScreen.isOpen()) {
            names.add("Друг");
            distances.add("5 м");
        }
        if (names.isEmpty()) return;

        TextRenderer tr = mc.textRenderer;
        int count = names.size();
        int widest = 0;
        for (int i = 0; i < count; i++) {
            widest = Math.max(widest, 18 + tr.getWidth(names.get(i)) + 12 + tr.getWidth(distances.get(i)) + 8);
        }

        int w = Math.max(110, widest);
        int h = 23 + count * 13 + 3;
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Draw.rounded(ctx, x, y, w, h, 6, 0xD0121218);
        ctx.drawTextWithShadow(tr, "Friends", x + 8, y + 7, 0xFFFFFFFF);
        ctx.fill(x + 8, y + 18, x + w - 8, y + 19, 0xFF2A2A38);

        int ry = y + 23;
        for (int i = 0; i < count; i++) {
            Draw.rounded(ctx, x + 8, ry + 2, 5, 5, 2, 0xFF55FF77);
            ctx.drawTextWithShadow(tr, names.get(i), x + 18, ry, 0xFFFFFFFF);
            ctx.drawTextWithShadow(tr, distances.get(i), x + w - 8 - tr.getWidth(distances.get(i)), ry, 0xFF9096A8);
            ry += 13;
        }

        bx = x;
        by = y;
        bw = w;
        bh = h;
        hasBounds = true;
    }
}
