package com.moonbn.module.impl;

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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Числа урона: над целью всплывает число полученного урона (или лечения). Только на твоём экране. */
public class DamageText extends Feature {
    private static final class Popup {
        Vec3d pos;
        String text;
        int rgb;
        long born;
    }

    private final NumberSetting range = number("range", "Дальность (блоки)", 32, 4, 100, 2);
    private final NumberSetting duration = number("duration", "Сколько живёт число (тики)", 30, 10, 80, 5);
    private final NumberSetting scale = number("scale", "Размер (в процентах)", 100, 50, 250, 10);
    private final BooleanSetting playersOnly = bool("players", "Только игроки", false);
    private final BooleanSetting self = bool("self", "Показывать и мой урон", false);
    private final BooleanSetting heal = bool("heal", "Показывать лечение", false);

    private final Map<Integer, Float> last = new HashMap<>();
    private final List<Popup> popups = new ArrayList<>();
    private int tick;

    public DamageText() {
        super("damagetext", "Damage Text",
                "Над получившей урон целью всплывает число потерянного здоровья. По желанию показывает лечение, "
                        + "только игроков и твой собственный урон. Видно только тебе.",
                Category.VISUAL);
    }

    @Override
    protected void onDisable() {
        last.clear();
        popups.clear();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        Set<Integer> present = new HashSet<>();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || entity instanceof ArmorStandEntity) continue;
            if (living == mc.player && !self.get()) continue;
            if (playersOnly.get() && !(living instanceof PlayerEntity)) continue;
            if (mc.player.distanceTo(living) > range.get()) continue;

            int id = living.getId();
            present.add(id);
            float hp = living.getHealth();
            Float before = last.put(id, hp);
            if (before == null) continue;

            float diff = before - hp;
            if (diff >= 0.4f) spawn(mc, living, "-" + format(diff), 0xFFFF5566);
            else if (diff <= -0.4f && heal.get()) spawn(mc, living, "+" + format(-diff), 0xFF55FF77);
        }

        // раз в 5 секунд убираем из памяти тех, кого уже нет рядом
        if (++tick % 100 == 0) last.keySet().retainAll(present);
        long now = System.currentTimeMillis();
        long life = duration.getInt() * 50L;
        popups.removeIf(p -> now - p.born > life);
    }

    private static String format(float value) {
        return value >= 10 ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
    }

    private void spawn(MinecraftClient mc, LivingEntity entity, String text, int rgb) {
        if (popups.size() >= 40) popups.remove(0);
        Popup p = new Popup();
        p.pos = new Vec3d(entity.getX() + (mc.world.random.nextDouble() - 0.5) * 0.6,
                entity.getY() + entity.getHeight() + 0.2,
                entity.getZ() + (mc.world.random.nextDouble() - 0.5) * 0.6);
        p.text = text;
        p.rgb = rgb;
        p.born = System.currentTimeMillis();
        popups.add(p);
    }

    @Override
    public void onHud(DrawContext ctx) {
        if (popups.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        long life = Math.max(1, duration.getInt() * 50L);
        float s = (float) (scale.get() / 100.0);

        for (Popup p : new ArrayList<>(popups)) {
            float t = (now - p.born) / (float) life;
            if (t < 0 || t > 1) continue;
            int alpha = (int) (255 * (1.0f - t * t));
            if (alpha < 8) continue;

            int[] screen = Projection.project(mc, p.pos.add(0.0, t * 1.0, 0.0));
            if (screen == null) continue;

            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate((float) screen[0], (float) screen[1]);
            ctx.getMatrices().scale(s, s);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, p.text, 0, -4, (alpha << 24) | p.rgb);
            ctx.getMatrices().popMatrix();
        }
    }
}
