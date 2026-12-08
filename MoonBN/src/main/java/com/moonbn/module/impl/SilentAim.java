package com.moonbn.module.impl;

import com.moonbn.gui.Anim;
import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.Projection;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * Silent Aim: автоматически выбирает цель и наносит удары, не поворачивая камеру игрока
 * (поэтому «silent»). Работает как авто-атака: удар уходит в цель, даже если смотришь мимо.
 * Категории целей (игроки, друзья, союзники, мобы, манекены) и задержка атаки настраиваются отдельно.
 * Удар выполняется тем же способом, что и в KillAura (interactionManager.attackEntity + swingHand),
 * но без какого-либо изменения углов камеры.
 */
public class SilentAim extends Feature {
    private static SilentAim instance;
    private static boolean active;
    private static LivingEntity current;

    // --- атака ---
    private final BooleanSetting autoAttack = bool("autoattack", "Автоматическая атака", true);
    private final BooleanSetting cooldown = bool("cooldown", "Учитывать кулдаун оружия", true);
    private final NumberSetting delay = number("delay", "Задержка между атаками (тики)", 10, 1, 20, 1);
    private final NumberSetting jitter = number("jitter", "Случайная задержка (макс. тики)", 4, 0, 10, 1);

    // --- выбор цели ---
    private final NumberSetting range = number("range", "Радиус обнаружения (блоки)", 4.0, 1.0, 8.0, 0.1);
    private final NumberSetting fov = number("fov", "Угол обзора (градусы)", 60, 10, 180, 5);
    private final BooleanSetting fullAngle = bool("fullangle", "Атаковать под любым углом (360°)", true);
    private final NumberSetting priority = number("priority", "Приоритет: 1 к прицелу, 2 ближайшая, 3 меньше ХП", 1, 1, 3, 1);
    private final BooleanSetting players = bool("players", "Целиться в игроков", true);
    private final BooleanSetting friends = bool("friends", "Целиться в друзей", false);
    private final BooleanSetting allies = bool("allies", "Целиться в союзников (команда)", false);
    private final BooleanSetting hostile = bool("hostile", "Целиться в враждебных мобов", true);
    private final BooleanSetting passive = bool("passive", "Целиться в мирных мобов", false);
    private final BooleanSetting stands = bool("stands", "Целиться в манекены (Armor Stand)", true);
    private final BooleanSetting walls = bool("walls", "Игнорировать стены", false);

    // --- индикатор ---
    private final BooleanSetting indicator = bool("indicator", "Показывать индикатор цели", true);
    private final NumberSetting indicatorStyle = number("istyle", "Индикатор: 1 рамка, 2 прицел, 3 точка", 1, 1, 3, 1);
    private final NumberSetting indicatorSize = number("isize", "Размер индикатора", 1.0, 0.5, 2.5, 0.1);
    private final BooleanSetting targetInfo = bool("targetinfo", "Показывать информацию о цели (имя, ХП, дистанция)", true);

    private int tickCooldown;

    private static final java.util.Random RANDOM = new java.util.Random();

    public SilentAim() {
        super("silentaim", "Silent Aim",
                "Автоматически выбирает цель и наносит удары, не поворачивая камеру. "
                        + "Категории целей и задержка атаки настраиваются отдельно.",
                Category.SILENT);
        instance = this;
    }

    public static boolean isActive() {
        return active;
    }

    public static LivingEntity current() {
        return current;
    }

    @Override
    protected void onEnable() {
        active = true;
    }

    @Override
    protected void onDisable() {
        active = false;
        current = null;
        tickCooldown = 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (!active || player == null || mc.world == null || mc.interactionManager == null) {
            current = null;
            return;
        }
        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem()) {
            current = null;
            return;
        }

        tickCooldown++;
        current = findTarget(mc, player);
        if (!autoAttack.get() || current == null) return;

        int effectiveDelay = Humanizer.delayJitter(delay.getInt(), jitter.getInt());

        boolean ready;
        if (cooldown.get()) {
            ready = player.getAttackCooldownProgress(0.5f) >= 1.0f && tickCooldown >= effectiveDelay;
        } else {
            ready = tickCooldown >= effectiveDelay;
        }
        if (!ready || !Combat.allow(mc, player, current)) return;

        tickCooldown = 0;
        mc.interactionManager.attackEntity(player, current);
        player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(current);
    }

    /**
     * Вызывается из миксина перед обычным ударом (ручной режим). Возвращает true, если удар перенаправлен.
     */
    public static boolean tryRedirect(MinecraftClient mc) {
        if (!active || instance == null || mc.player == null || mc.world == null || mc.interactionManager == null) {
            return false;
        }
        if (mc.currentScreen != null || !mc.player.isAlive()) return false;

        LivingEntity target = findTarget(mc, mc.player);
        if (target == null) return false;

        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(target);
        return true;
    }

    private static LivingEntity findTarget(MinecraftClient mc, ClientPlayerEntity player) {
        Vec3d eye = player.getEyePos();
        double maxRange = instance.range.get();
        double maxAngle = instance.fov.get() / 2.0;
        boolean angleLimited = !instance.fullAngle.get();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        double bestDistance = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !isValid(player, living)) continue;

            double distance = Combat.distanceToBox(eye, living.getBoundingBox());
            if (distance > maxRange) continue;
            if (!instance.walls.get() && !player.canSee(living)) continue;

            if (angleLimited) {
                double angle = Combat.angleTo(player, living.getBoundingBox().getCenter());
                if (angle > maxAngle) continue;
            }

            double score = switch (instance.priority.getInt()) {
                case 2 -> distance;
                case 3 -> living.getHealth() + living.getAbsorptionAmount();
                default -> {
                    double angle = Combat.angleTo(player, living.getBoundingBox().getCenter());
                    yield angle;
                }
            };
            if (score < bestScore || (score == bestScore && distance < bestDistance)) {
                best = living;
                bestScore = score;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean isValid(ClientPlayerEntity self, LivingEntity entity) {
        if (entity == self || !entity.isAlive()) return false;
        if (entity instanceof ArmorStandEntity) return instance.stands.get();
        if (entity instanceof PlayerEntity other) {
            if (AntiBot.isBot(other)) return false;
            if (Friends.protects(other) && !instance.friends.get()) return false;
            if (Teams.protects(self, other) && !instance.allies.get()) return false;
            return instance.players.get() && !other.isSpectator();
        }
        if (entity instanceof Monster) return instance.hostile.get();
        return instance.passive.get();
    }

    @Override
    public void onHud(DrawContext ctx) {
        if (!active || !indicator.get()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        LivingEntity t = current;
        if (t == null || !t.isAlive() || t.isRemoved()) return;

        Vec3d head = WorldDraw.pos(t).add(0, t.getHeight() + 0.2, 0);
        int[] p = Projection.project(mc, head);
        if (p == null) return;

        int x = p[0];
        int y = p[1];
        double phase = (System.currentTimeMillis() % 1200L) / 1200.0;
        float pulse = Anim.to("sa_pulse", (float) phase, 6.0f);
        int alpha = 150 + (int) (90 * Math.sin(pulse * Math.PI));
        int base = Draw.ACCENT_TEXT;
        int color = Lines.withAlpha(base, alpha);
        int size = Math.max(6, (int) (12 * indicatorSize.get() * (0.9 + 0.2 * Math.sin(pulse * Math.PI))));

        switch (indicatorStyle.getInt()) {
            case 2 -> {
                int len = (int) (size * 1.3);
                int inner = size / 2;
                Draw.line(ctx, x - len, y, x - inner, y, color);
                Draw.line(ctx, x + inner, y, x + len, y, color);
                Draw.line(ctx, x, y - len, x, y - inner, color);
                Draw.line(ctx, x, y + inner, x, y + len, color);
            }
            case 3 -> {
                Draw.rounded(ctx, x - 3, y - 3, 7, 7, 3, color);
            }
            default -> {
                int h = size / 2;
                int q = size / 4;
                Draw.line(ctx, x - h, y - h, x - q, y - h, color);
                Draw.line(ctx, x - h, y - h, x - h, y - q, color);
                Draw.line(ctx, x + q, y - h, x + h, y - h, color);
                Draw.line(ctx, x + h, y - h, x + h, y - q, color);
                Draw.line(ctx, x - h, y + q, x - h, y + h, color);
                Draw.line(ctx, x - h, y + h, x - q, y + h, color);
                Draw.line(ctx, x + q, y + h, x + h, y + h, color);
                Draw.line(ctx, x + h, y + q, x + h, y + h, color);
                Draw.rounded(ctx, x - 3, y - 3, 7, 7, 2, Lines.withAlpha(base, alpha / 3));
            }
        }

        if (targetInfo.get()) {
            String name = t.getName().getString();
            double dist = mc.player.distanceTo(t);
            String line = String.format(java.util.Locale.ROOT, "%s  %.1f ХП  %.1f м", name, t.getHealth(), dist);
            int tw = mc.textRenderer.getWidth(line);
            int bx = x - tw / 2;
            int by = y + size + 4;
            Draw.rounded(ctx, bx - 4, by - 2, tw + 8, 11, 3, 0x99000000);
            ctx.drawTextWithShadow(mc.textRenderer, line, bx, by, Draw.ACCENT_TEXT);
        }
    }
}
