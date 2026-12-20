package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;

/**
 * GPS: навигация к координатам по команде {@code .gps X Z}.
 * <p>
 * Если на игроке есть элитра — летит к цели (взлетает, раскрывает элитру, разгоняется фейерверками).
 * Если элитры нет — идёт пешком (спринт + прыжки через препятствия).
 * <p>
 * Команды: {@code .gps X Z} — лететь к координатам, {@code .gps off} — остановиться.
 */
public class Gps extends Feature {
    private static int targetX;
    private static int targetY;
    private static int targetZ;
    private static boolean active;

    private final NumberSetting distance = number("distance", "Остановиться на расстоянии (блоки)", 2.0, 1.0, 10.0, 0.5);
    private final BooleanSetting sprint = bool("sprint", "Бежать (спринт)", true);
    private final BooleanSetting jump = bool("jump", "Прыгать через препятствия", true);
    private final NumberSetting turn = number("turn", "Скорость поворота (градусы за тик)", 25, 5, 90, 5);
    private final BooleanSetting takeoff = bool("takeoff", "Сам взлетать на элитре", true);
    private final BooleanSetting boost = bool("boost", "Разгоняться фейерверками в полёте", true);

    private int boostTimer;
    private boolean jumpPulse;
    private boolean warnedElytra;

    public Gps() {
        super("gps", "GPS",
                "Навигация к координатам по команде .gps X Z. С элитрой летит, без элитры идёт пешком.",
                Category.MOVEMENT);
        setEnabledSilently(true);
    }

    // ---------- управление из команды ----------

    /** Запускает навигацию к координатам. */
    public static void goTo(int x, int z) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        targetX = x;
        targetY = (int) Math.floor(mc.player.getY());
        targetZ = z;
        active = true;
        Gps gps = get();
        if (gps != null) gps.warnedElytra = false;
        message(mc, "GPS: маршрут к " + x + " " + z + " (элитра: " + hasElytra(mc.player) + ")", Formatting.GREEN);
    }

    /** Останавливает навигацию. */
    public static void stop() {
        active = false;
        releaseKeys(MinecraftClient.getInstance());
    }

    public static boolean isActive() {
        return active;
    }

    private static Gps get() {
        Object f = FeatureManager.get("gps");
        return f instanceof Gps ? (Gps) f : null;
    }

    private static boolean hasElytra(ClientPlayerEntity player) {
        return player != null && player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
    }

    private static void message(MinecraftClient mc, String text, Formatting color) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("moon_bn > " + text).formatted(color), true);
    }

    private static void releaseKeys(MinecraftClient mc) {
        if (mc == null || mc.options == null) return;
        mc.options.forwardKey.setPressed(false);
        mc.options.sprintKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
    }

    // ---------- тик ----------

    @Override
    protected void onDisable() {
        active = false;
        releaseKeys(MinecraftClient.getInstance());
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (!active || player == null || mc.world == null) return;
        if (mc.currentScreen != null) {
            releaseKeys(mc);
            return;
        }

        double dx = targetX + 0.5 - player.getX();
        double dz = targetZ + 0.5 - player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        // Если дошли — останавливаемся
        if (horizontal <= distance.get()) {
            stop();
            message(mc, "GPS: вы на месте", Formatting.GREEN);
            return;
        }

        // Поворот к цели
        float wanted = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float step = (float) turn.get();
        float delta = MathHelper.clamp(MathHelper.wrapDegrees(wanted - player.getYaw()), -step, step);
        player.setYaw(player.getYaw() + delta);

        boolean hasElytra = hasElytra(player);
        boolean gliding = Util.isGliding(player);
        boolean targetHigh = targetY > player.getY() + 2.5;

        // Взлёт на элитре, если цель выше и элитра есть
        if (hasElytra && takeoff.get() && targetHigh && !gliding && !player.isTouchingWater()) {
            mc.options.forwardKey.setPressed(true);
            mc.options.sprintKey.setPressed(true);
            if (player.isOnGround()) {
                mc.options.jumpKey.setPressed(true);
            } else if (player.getVelocity().y < 0) {
                jumpPulse = !jumpPulse;
                mc.options.jumpKey.setPressed(jumpPulse);
            } else {
                jumpPulse = false;
                mc.options.jumpKey.setPressed(false);
            }
            if (!warnedElytra) {
                warnedElytra = true;
                message(mc, "GPS: взлетаю на элитре", Formatting.YELLOW);
            }
            return;
        }

        // Полёт на элитре
        if (gliding) {
            double dy = targetY - player.getEyeY();
            double distance3d = Math.sqrt(horizontal * horizontal + dy * dy);

            float wantedPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
            wantedPitch = MathHelper.clamp(wantedPitch, -75.0f, 75.0f);
            float pitchStep = MathHelper.clamp(wantedPitch - player.getPitch(), -step, step);
            player.setPitch(MathHelper.clamp(player.getPitch() + pitchStep, -90.0f, 90.0f));

            // Разгон фейерверком
            if (boostTimer > 0) boostTimer--;
            if (boost.get() && gliding && distance3d > 7.0 && boostTimer == 0
                    && player.getVelocity().length() < 1.7) {
                Feature rocket = FeatureManager.get("elytraboost");
                if (rocket instanceof ElytraBoost eb && eb.launch(mc, false)) boostTimer = 20;
            }

            mc.options.forwardKey.setPressed(true);
            mc.options.sprintKey.setPressed(false);
            mc.options.jumpKey.setPressed(false);
            return;
        }

        // Пешком: спринт + прыжки
        boolean far = horizontal > distance.get();
        mc.options.forwardKey.setPressed(far);
        mc.options.sprintKey.setPressed(far && sprint.get() && horizontal > 6.0);

        boolean needJump = jump.get() && far
                && ((player.horizontalCollision && player.isOnGround())
                || (player.isTouchingWater() && targetY > player.getY() + 0.5));
        mc.options.jumpKey.setPressed(needJump);
    }
}
