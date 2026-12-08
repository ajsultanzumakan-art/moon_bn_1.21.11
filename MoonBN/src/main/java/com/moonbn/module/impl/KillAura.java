package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Обычная КиллАура: бьёт одну цель в радиусе (с наименьшим ХП или ближайшую), друзей не трогает.
 * Без подгонки под какой-либо античит. Для одиночной игры и серверов, где читы разрешены.
 */
public class KillAura extends Feature {
    private final NumberSetting range = number("range", "Радиус атаки", 3.0, 1.0, 6.0, 0.1);
    private final BooleanSetting cooldown = bool("cooldown", "Учитывать кулдаун оружия", true);
    private final NumberSetting delay = number("delay", "Задержка без кулдауна (тики)", 10, 1, 20, 1);
    private final NumberSetting priority = number("priority", "Target Priority: 1 Lowest HP, 2 Closest, 3 Nearest To Crosshair", 1, 1, 3, 1);
    private final BooleanSetting players = bool("players", "Бить игроков", true);
    private final BooleanSetting hostile = bool("hostile", "Бить враждебных мобов", true);
    private final BooleanSetting passive = bool("passive", "Бить мирных мобов", false);
    private final BooleanSetting rotate = bool("camera", "Поворачивать камеру к цели", false);
    private final BooleanSetting walls = bool("walls", "Бить сквозь стены", false);
    private final NumberSetting fov = number("fov", "Угол выбора цели от прицела (градусы, 360 = все)", 360, 30, 360, 10);
    private final BooleanSetting marker = bool("marker", "Target Marker (ring under target)", true);
    private final BooleanSetting holdAttack = bool("holdattack", "Работать только при зажатой кнопке атаки", false);

    // --- Legit / stealth ---
    private final BooleanSetting legit = bool("legit", "Режим Legit (плавный доворот + джиттер)", false);
    private final NumberSetting rotSpeed = number("rotspeed", "Скорость доворота камеры (град/тик)", 8, 1, 30, 1);
    private final NumberSetting jitter = number("jitter", "Случайная задержка атаки (макс. тики)", 3, 0, 10, 1);

    private final BooleanSetting spearOnly = bool("spear", "Spear Aura: only while holding a spear", false);

    private int ticksSinceAttack;
    private LivingEntity current;

    private static final java.util.Random RANDOM = new java.util.Random();

    public KillAura() {
        super("killaura", "Kill Aura",
                "Бьёт одну цель в радиусе. Приоритет цели: наименьшее ХП, ближайшая или ближе всех к прицелу. Друзья не бьются. Сервер сам ограничивает дальность удара.",
                Category.COMBAT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem()) return;

        if (spearOnly.get() && !holdingSpear(player)) { current = null; return; }
        if (holdAttack.get() && !mc.options.attackKey.isPressed()) return;
        ticksSinceAttack++;

        LivingEntity target = findTarget(mc, player);
        current = target;
        if (target == null) return;

        if (rotate.get()) {
            if (legit.get()) lookAtSmooth(player, target, (float) rotSpeed.get());
            else lookAt(player, target);
        }

        int effectiveDelay = delay.getInt();
        if (legit.get() && jitter.getInt() > 0) {
            effectiveDelay += RANDOM.nextInt(jitter.getInt() + 1);
        }

        boolean ready = cooldown.get()
                ? player.getAttackCooldownProgress(0.5f) >= 1.0f
                : ticksSinceAttack >= effectiveDelay;
        if (!ready || !Combat.allow(mc, player, target)) return;

        ticksSinceAttack = 0;
        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(target);
    }

    @Override
    public void onWorld() {
        LivingEntity t = current;
        if (!marker.get() || t == null || !t.isAlive() || t.isRemoved()) return;
        com.moonbn.gui.WorldDraw.walls(false);
        com.moonbn.gui.WorldDraw.ring(com.moonbn.gui.WorldDraw.pos(t).add(0, 0.05, 0), t.getWidth() * 0.9, com.moonbn.gui.Draw.ACCENT, 2.0, 32, 0);
    }

    private static boolean holdingSpear(ClientPlayerEntity player) {
        net.minecraft.util.Identifier id = net.minecraft.registry.Registries.ITEM.getId(player.getMainHandStack().getItem());
        return id.getPath().endsWith("_spear");
    }

    private LivingEntity findTarget(MinecraftClient mc, ClientPlayerEntity player) {
        Vec3d eye = player.getEyePos();
        double maxRange = range.get();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        double bestDistance = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !isValid(player, living)) continue;

            double distance = distanceToBox(eye, living.getBoundingBox());
            if (distance > maxRange) continue;
            if (!walls.get() && !player.canSee(living)) continue;
            if (fov.get() < 360 && Combat.angleTo(player, living.getBoundingBox().getCenter()) > fov.get() / 2.0) continue;

            // Очки: меньше — лучше. По умолчанию это ХП (с поглощением), при равенстве — кто ближе
            double score = switch (priority.getInt()) {
                case 2 -> distance;
                case 3 -> Combat.angleTo(player, living.getBoundingBox().getCenter());
                default -> living.getHealth() + living.getAbsorptionAmount();
            };
            if (score < bestScore || (score == bestScore && distance < bestDistance)) {
                best = living;
                bestScore = score;
                bestDistance = distance;
            }
        }
        return best;
    }

    private boolean isValid(ClientPlayerEntity self, LivingEntity entity) {
        if (entity == self || !entity.isAlive() || entity instanceof ArmorStandEntity) return false;
        if (entity instanceof PlayerEntity other) {
            if (Friends.protects(other) || Teams.protects(self, other) || AntiBot.isBot(other)) return false;
            return players.get() && !other.isSpectator();
        }
        if (entity instanceof Monster) return hostile.get();
        return passive.get();
    }

    private static double distanceToBox(Vec3d point, Box box) {
        double x = MathHelper.clamp(point.x, box.minX, box.maxX);
        double y = MathHelper.clamp(point.y, box.minY, box.maxY);
        double z = MathHelper.clamp(point.z, box.minZ, box.maxZ);
        return point.distanceTo(new Vec3d(x, y, z));
    }

    private static void lookAt(ClientPlayerEntity player, LivingEntity target) {
        Vec3d eye = player.getEyePos();
        Vec3d to = Humanizer.aimPoint(target);
        double dx = to.x - eye.x;
        double dy = to.y - eye.y;
        double dz = to.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        player.setPitch((float) -Math.toDegrees(Math.atan2(dy, horizontal)));
    }

    /** Плавный доворот: поворачивает камеру к цели не мгновенно, а с ограничением скорости (град/тик). */
    private static void lookAtSmooth(ClientPlayerEntity player, LivingEntity target, float maxDegreesPerTick) {
        Vec3d eye = player.getEyePos();
        Vec3d to = Humanizer.aimPoint(target);
        double dx = to.x - eye.x;
        double dy = to.y - eye.y;
        double dz = to.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

        float dyaw = MathHelper.wrapDegrees(targetYaw - player.getYaw());
        float dpitch = MathHelper.wrapDegrees(targetPitch - player.getPitch());
        float maxStep = Math.max(0.5f, Humanizer.rotStep(maxDegreesPerTick));
        dyaw = MathHelper.clamp(dyaw, -maxStep, maxStep);
        dpitch = MathHelper.clamp(dpitch, -maxStep, maxStep);
        player.setYaw(player.getYaw() + dyaw);
        player.setPitch(player.getPitch() + dpitch);
    }
}
