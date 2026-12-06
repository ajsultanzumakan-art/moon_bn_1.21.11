package com.moonbn.module.impl;

import com.moonbn.gui.Lines;
import com.moonbn.gui.Projection;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** ХП-ESP: полоска здоровья рядом с каждым существом, видна сквозь стены. Полоска меняется плавно. */
public class HealthEsp extends Feature {
    private final NumberSetting range = number("range", "Дальность (блоки)", 48, 8, 120, 4);
    private final BooleanSetting players = bool("players", "Игроки", true);
    private final BooleanSetting hostile = bool("hostile", "Враждебные мобы", false);
    private final BooleanSetting passive = bool("passive", "Мирные мобы", false);
    private final NumberSetting side = number("side", "Сторона: 1 слева, 2 справа, 3 снизу", 1, 1, 3, 1);
    private final NumberSetting width = number("width", "Толщина полоски", 3, 2, 8, 1);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (в процентах)", 90, 10, 100, 5);
    private final BooleanSetting number = bool("number", "Показывать число ХП", true);
    private final BooleanSetting animate = bool("animate", "Плавное изменение полоски", true);
    private final NumberSetting animSpeed = number("animspeed", "Скорость анимации (процентов за кадр)", 15, 5, 60, 5);
    private final NumberSetting maxCount = number("max", "Не больше существ за кадр", 15, 1, 40, 1);

    private final Map<Integer, Float> shown = new HashMap<>();
    private int ticks;

    public HealthEsp() {
        super("healthesp", "Health ESP",
                "Рядом с игроками и мобами рисует полоску здоровья с числом. Можно выбрать сторону, толщину, прозрачность "
                        + "и скорость плавного изменения. Видна сквозь стены.",
                Category.VISUAL);
    }

    @Override
    protected void onDisable() {
        shown.clear();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (++ticks % 100 == 0 && mc.world != null) {
            Set<Integer> alive = new HashSet<>();
            for (Entity e : mc.world.getEntities()) alive.add(e.getId());
            shown.keySet().retainAll(alive);
        }
    }

    private boolean accept(LivingEntity e) {
        if (e instanceof ArmorStandEntity || !e.isAlive()) return false;
        if (e instanceof PlayerEntity p) return players.get() && !p.isSpectator();
        if (e instanceof Monster) return hostile.get();
        return passive.get();
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        int a = (int) (alpha.get() * 255 / 100);
        double maxRange = range.get() * FpsBoost.rangeScale();
        int drawn = 0;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity e) || e == mc.player || !accept(e)) continue;
            if (mc.player.distanceTo(e) > maxRange) continue;
            if (drawn >= maxCount.getInt()) break;

            int[] bounds = screenBounds(mc, com.moonbn.gui.WorldDraw.box(e));
            if (bounds == null) continue;
            int x1 = bounds[0], y1 = bounds[1], x2 = bounds[2], y2 = bounds[3];
            if (y2 - y1 < 6 || x2 - x1 < 3) continue;
            drawn++;

            float max = Math.max(1f, e.getMaxHealth());
            float hp = Math.max(0f, e.getHealth());
            float value = hp;
            if (animate.get()) {
                float prev = shown.getOrDefault(e.getId(), hp);
                value = prev + (hp - prev) * (float) (animSpeed.get() / 100.0);
                shown.put(e.getId(), value);
            }
            float f = Math.max(0f, Math.min(1f, value / max));
            int color = Lines.withAlpha(f > 0.5f ? 0xFF55FF77 : f > 0.25f ? 0xFFFFD84D : 0xFFFF5566, a);
            int back = Lines.withAlpha(0xFF0E0E16, a);
            int w = width.getInt();

            int sideMode = side.getInt();
            if (sideMode == 3) {
                int bw = x2 - x1;
                ctx.fill(x1, y2 + 2, x2, y2 + 2 + w, back);
                ctx.fill(x1, y2 + 2, x1 + Math.round(bw * f), y2 + 2 + w, color);
            } else {
                int bx = sideMode == 1 ? x1 - 2 - w : x2 + 2;
                int bh = y2 - y1;
                ctx.fill(bx, y1, bx + w, y2, back);
                ctx.fill(bx, y2 - Math.round(bh * f), bx + w, y2, color);
                if (number.get()) {
                    String text = String.format(Locale.ROOT, "%.0f", hp);
                    int tx = sideMode == 1 ? bx - mc.textRenderer.getWidth(text) - 2 : bx + w + 2;
                    ctx.drawTextWithShadow(mc.textRenderer, text, tx, Math.max(y1, y2 - Math.round(bh * f) - 4), 0xFFFFFFFF);
                }
            }
        }
    }

    /** Экранный прямоугольник вокруг бокса: {левый, верх, правый, низ} или null, если часть бокса за камерой. */
    static int[] screenBounds(MinecraftClient mc, Box b) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? b.minX : b.maxX;
            double y = (i & 2) == 0 ? b.minY : b.maxY;
            double z = (i & 4) == 0 ? b.minZ : b.maxZ;
            int[] p = Projection.project(mc, new Vec3d(x, y, z));
            if (p == null) return null;
            minX = Math.min(minX, p[0]);
            minY = Math.min(minY, p[1]);
            maxX = Math.max(maxX, p[0]);
            maxY = Math.max(maxY, p[1]);
        }
        return new int[]{minX, minY, maxX, maxY};
    }
}
