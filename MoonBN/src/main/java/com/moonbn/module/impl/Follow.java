package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Преследование игрока: выбери игрока во вкладке «Игроки», затем включи преследование кнопкой в меню или клавишей функции.
 * Идёт к цели по прямой, прыгает через препятствия. Поиска пути нет. Цель должна быть в зоне прорисовки.
 */
public class Follow extends Feature {
    private static String targetName = "";
    private static boolean following;

    private final NumberSetting distance = number("distance", "Остановиться на расстоянии (блоки)", 2.5, 1.0, 10.0, 0.5);
    private final BooleanSetting sprint = bool("sprint", "Бежать (спринт)", true);
    private final BooleanSetting jump = bool("jump", "Прыгать через препятствия", true);
    private final NumberSetting turn = number("turn", "Скорость поворота (градусы за тик)", 25, 5, 90, 5);
    private final BooleanSetting air = bool("air", "Преследовать в воздухе на элитре (наводка вверх и вниз)", true);
    private final BooleanSetting takeoff = bool("takeoff", "Сам взлетать, если цель в воздухе (нужна элитра)", true);
    private final BooleanSetting boost = bool("boost", "Разгоняться фейерверками в полёте", true);
    private final BooleanSetting attack = bool("attack", "Бить цель, когда она в досягаемости", true);
    private final NumberSetting reach = number("reach", "Дальность удара", 3.0, 1.0, 6.0, 0.1);
    private final BooleanSetting maceInAir = bool("mace", "Брать булаву из хотбара в воздухе", true);

    private boolean warnedMissing;
    private int boostTimer;
    private boolean jumpPulse;

    public Follow() {
        super("follow", "Follow",
                "Идёт за выбранным игроком. Выбери игрока во вкладке «Игроки», затем нажми «Преследовать» там "
                        + "или назначь клавишу этой функции. Идёт по прямой и прыгает через препятствия, поиска пути нет.",
                Category.MOVEMENT);
        setEnabledSilently(true);
    }

    // ---------- состояние ----------

    public static String target() {
        return targetName;
    }

    public static void setTarget(String name) {
        targetName = name == null ? "" : name;
    }

    public static boolean isFollowing() {
        return following;
    }

    public static void setFollowing(boolean value) {
        following = value;
        if (!value) releaseKeys(MinecraftClient.getInstance());
    }

    /** Включает или выключает преследование (из меню и по клавише). */
    public static void toggleFollowing() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (targetName.isEmpty()) {
            message(mc, "Сначала выбери игрока во вкладке «Игроки»", Formatting.RED);
            return;
        }
        setFollowing(!following);
        message(mc, following ? "Преследую: " + targetName : "Преследование остановлено", following ? Formatting.GREEN : Formatting.YELLOW);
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

    // ---------- клавиша и тик ----------

    @Override
    public boolean hasCustomBind() {
        return true;
    }

    @Override
    public void onBindPressed(MinecraftClient mc) {
        if (isEnabled()) toggleFollowing();
    }

    @Override
    protected void onDisable() {
        following = false;
        releaseKeys(MinecraftClient.getInstance());
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (!following || player == null || mc.world == null) return;
        if (mc.currentScreen != null) {
            releaseKeys(mc);
            return;
        }

        PlayerEntity target = null;
        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other != player && other.getName().getString().equalsIgnoreCase(targetName)) {
                target = other;
                break;
            }
        }
        if (target == null) {
            releaseKeys(mc);
            if (!warnedMissing) {
                message(mc, targetName + " вне зоны прорисовки, жду", Formatting.YELLOW);
                warnedMissing = true;
            }
            return;
        }
        warnedMissing = false;

        double dx = target.getX() - player.getX();
        double dz = target.getZ() - player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        // поворот к цели
        float wanted = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float step = (float) turn.get();
        float delta = MathHelper.clamp(MathHelper.wrapDegrees(wanted - player.getYaw()), -step, step);
        player.setYaw(player.getYaw() + delta);

        // полёт на элитре: цель берём в 3D, камера наводится ещё и по высоте
        boolean hasElytra = player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        boolean airborne = air.get() && !player.isOnGround() && !player.isTouchingWater() && hasElytra;
        if (attack.get()) hit(mc, player, target, airborne);

        // цель в воздухе: взлетаем сами. Прыжок, затем на падении жмём пробел ещё раз, это раскрывает элитру
        boolean gliding = isGliding(player);
        boolean targetHigh = !target.isOnGround() && !target.isTouchingWater()
                && (target.getY() > player.getY() + 2.5 || target.getVelocity().horizontalLength() > 0.6);
        if (takeoff.get() && air.get() && hasElytra && targetHigh && !gliding && !player.isTouchingWater()) {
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
            return;
        }

        if (airborne) {
            double dy = target.getBodyY(0.5) - player.getEyeY();
            double distance3d = Math.sqrt(horizontal * horizontal + dy * dy);
            boolean farAir = distance3d > distance.get();

            float wantedPitch = farAir ? (float) -Math.toDegrees(Math.atan2(dy, horizontal)) : 0.0f;
            wantedPitch = MathHelper.clamp(wantedPitch, -75.0f, 75.0f);
            float pitchStep = MathHelper.clamp(wantedPitch - player.getPitch(), -step, step);
            player.setPitch(MathHelper.clamp(player.getPitch() + pitchStep, -90.0f, 90.0f));

            // разгон фейерверком, если летим медленно и цель далеко
            if (boostTimer > 0) boostTimer--;
            if (boost.get() && gliding && farAir && distance3d > 7.0 && boostTimer == 0
                    && player.getVelocity().length() < 1.7) {
                Feature rocket = FeatureManager.get("elytraboost");
                if (rocket instanceof ElytraBoost eb && eb.launch(mc, false)) boostTimer = 20;
            }

            mc.options.forwardKey.setPressed(false);
            mc.options.sprintKey.setPressed(false);
            mc.options.jumpKey.setPressed(false);
            return;
        }

        boolean far = horizontal > distance.get();
        mc.options.forwardKey.setPressed(far);
        mc.options.sprintKey.setPressed(far && sprint.get() && horizontal > 6.0);

        boolean needJump = jump.get() && far
                && ((player.horizontalCollision && player.isOnGround())
                || (player.isTouchingWater() && target.getY() > player.getY() + 0.5));
        mc.options.jumpKey.setPressed(needJump);
    }

    /** Раскрыта ли элитра. Проверка по имени позы, чтобы не зависеть от переименований в маппингах. */
    private static boolean isGliding(ClientPlayerEntity player) {
        String pose = player.getPose().name();
        return pose.equals("GLIDING") || pose.equals("FALL_FLYING");
    }

    private static double distanceToBox(Vec3d point, Box box) {
        double x = MathHelper.clamp(point.x, box.minX, box.maxX);
        double y = MathHelper.clamp(point.y, box.minY, box.maxY);
        double z = MathHelper.clamp(point.z, box.minZ, box.maxZ);
        return point.distanceTo(new Vec3d(x, y, z));
    }

    /** Бьёт цель, когда она в досягаемости. В воздухе по настройке берёт булаву из хотбара. */
    private void hit(MinecraftClient mc, ClientPlayerEntity player, PlayerEntity target, boolean airborne) {
        if (mc.interactionManager == null) return;
        if (distanceToBox(player.getEyePos(), target.getBoundingBox()) > reach.get()) return;
        if (player.getAttackCooldownProgress(0.5f) < 1.0f) return;

        PlayerInventory inv = player.getInventory();
        int previous = inv.getSelectedSlot();
        if (airborne && maceInAir.get() && !player.getMainHandStack().isOf(Items.MACE)) {
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i).isOf(Items.MACE)) {
                    inv.setSelectedSlot(i);
                    break;
                }
            }
        }

        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        TargetHud.setTarget(target);
        inv.setSelectedSlot(previous);
    }
}
