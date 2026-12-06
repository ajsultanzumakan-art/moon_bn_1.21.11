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

/** Контур-ESP: объёмный каркас вокруг существа (12 рёбер) или только его углы. Видно сквозь стены. */
public class OutlineEsp extends Feature {
    private final NumberSetting range = number("range", "Дальность (блоки)", 48, 8, 120, 4);
    private final NumberSetting mode = number("mode", "Вид: 1 целый каркас, 2 только углы, 3 каркас с заливкой", 1, 1, 3, 1);
    private final BooleanSetting players = bool("players", "Игроки", true);
    private final BooleanSetting hostile = bool("hostile", "Враждебные мобы", false);
    private final BooleanSetting passive = bool("passive", "Мирные мобы", false);
    private final NumberSetting colorMode = number("color", "Цвет: 1 по здоровью, 2 акцентный, 3 белый, 4 красный", 2, 1, 4, 1);
    private final NumberSetting alpha = number("alpha", "Непрозрачность (в процентах)", 90, 10, 100, 5);
    private final NumberSetting thickness = number("thickness", "Толщина линий", 1.5, 0.5, 4, 0.5);
    private final NumberSetting fill = number("fill", "Заливка (процентов от непрозрачности, 0 = без)", 0, 0, 60, 5);
    private final BooleanSetting walls = bool("walls", "Видно сквозь стены", true);
    private final BooleanSetting friends = bool("friends", "Друзей показывать зелёным", true);
    private final NumberSetting maxCount = number("max", "Не больше существ за кадр", 12, 1, 40, 1);

    public OutlineEsp() {
        super("outlineesp", "Outline ESP",
                "Настоящий объёмный каркас вокруг игроков и мобов в 3D: целиком, только углы или с заливкой. Цвет по здоровью, акцентный, "
                        + "белый или красный, прозрачность и толщина настраиваются. Друзья зелёные.",
                Category.VISUAL);
    }

    private boolean accept(LivingEntity e) {
        if (e instanceof ArmorStandEntity || !e.isAlive()) return false;
        if (e instanceof PlayerEntity p) return players.get() && !p.isSpectator();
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
        double maxRange = range.get() * FpsBoost.rangeScale();
        int drawn = 0;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity e) || e == mc.player || !accept(e)) continue;
            if (mc.player.distanceTo(e) > maxRange) continue;
            if (drawn >= maxCount.getInt()) break;
            drawn++;

            Box b = WorldDraw.box(e).expand(0.02);
            int col = color(e);
            double th = thickness.get();
            int style = mode.getInt();
            if (style == 2) {
                WorldDraw.cornerBox(b, col, th, 0.3);
            } else {
                WorldDraw.outlineBox(b, col, th);
            }
            if (style == 3 || fill.get() > 0) {
                int fa = (int) ((col >>> 24) * (fill.get() > 0 ? fill.get() : 25) / 100.0);
                WorldDraw.fillBox(b, Lines.withAlpha(col, fa));
            }
        }
    }
}
