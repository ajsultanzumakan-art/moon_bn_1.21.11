package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

/** Подсветка выбранной цели: 3D-контур вокруг ближайшего врага/игрока в радиусе. */
public class TargetEsp extends Feature {
    private final NumberSetting range = number("range", "Дальность (блоки)", 16, 4, 64, 2);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (%)", 90, 10, 100, 5);
    private final NumberSetting thickness = number("thickness", "Толщина (px)", 2, 0.5, 5, 0.5);
    private final BooleanSetting walls = bool("walls", "Видно сквозь стены", true);
    private final BooleanSetting players = bool("players", "Игроки", true);
    private final BooleanSetting hostile = bool("hostile", "Враждебные мобы", false);
    private final BooleanSetting passive = bool("passive", "Мирные мобы", false);
    private final BooleanSetting friends = bool("friends", "Друзей показывать зелёным", true);
    private final NumberSetting colorMode = number("color", "Цвет: 1 по здоровью, 2 акцентный, 3 белый, 4 красный", 2, 1, 4, 1);
    private final BooleanSetting fill = bool("fill", "Полупрозрачная заливка", false);

    public TargetEsp() {
        super("targetesp", "Target ESP",
                "Подсвечивает выбранную цель — ближайшего игрока или моба в радиусе. Рамка видна сквозь стены, "
                        + "цвет, прозрачность и толщина настраиваются.",
                Category.VISUAL);
    }

    private boolean accept(LivingEntity e, MinecraftClient mc) {
        if (e instanceof ArmorStandEntity || !e.isAlive() || e == mc.player) return false;
        if (e instanceof PlayerEntity p) {
            if (p.isSpectator()) return false;
            return players.get();
        }
        if (e instanceof Monster) return hostile.get();
        return passive.get();
    }

    private int color(LivingEntity e) {
        int a = (int) (alpha.get() * 255 / 100);
        if (friends.get() && e instanceof PlayerEntity p && FriendManager.isFriend(p.getName().getString())) {
            return Lines.withAlpha(0xFF55FF77, a);
        }
        int base = switch (colorMode.getInt()) {
            case 1 -> {
                float f = Math.max(0f, Math.min(1f, e.getHealth() / Math.max(1f, e.getMaxHealth())));
                yield f > 0.5f ? 0xFF55FF77 : f > 0.25f ? 0xFFFFD84D : 0xFFFF5566;
            }
            case 3 -> 0xFFFFFFFF;
            case 4 -> 0xFFFF5566;
            default -> Draw.ACCENT_TEXT;
        };
        return Lines.withAlpha(base, a);
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        WorldDraw.walls(walls.get());

        double maxRange = range.get();
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity e) || !accept(e, mc)) continue;
            double d = mc.player.distanceTo(e);
            if (d > maxRange || d >= best) continue;
            best = d;
            target = e;
        }
        if (target == null) return;

        Box b = WorldDraw.box(target).expand(0.05);
        int col = color(target);
        double th = thickness.get();
        WorldDraw.outlineBox(b, col, th);
        if (fill.get()) {
            int fa = (int) ((col >>> 24) * 25 / 100.0);
            WorldDraw.fillBox(b, Lines.withAlpha(col, fa));
        }
    }
}