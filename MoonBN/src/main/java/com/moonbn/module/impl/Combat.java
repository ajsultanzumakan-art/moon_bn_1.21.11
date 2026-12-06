package com.moonbn.module.impl;

import com.moonbn.module.FeatureManager;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Общая часть боевых функций: проверка цели, общая захваченная цель, условия удара и временное нажатие клавиш. */
public final class Combat {
    private static LivingEntity locked;
    private static final List<Hold> HOLDS = new ArrayList<>();

    private static final class Hold {
        KeyBinding key;
        boolean value;
        int wait;
        int ticks;
    }

    private Combat() {}

    // ---------- захваченная цель (общая для ТаргетАуры и ТаргетАима) ----------

    public static LivingEntity locked() {
        if (locked != null && (locked.isRemoved() || !locked.isAlive())) locked = null;
        return locked;
    }

    public static void setLocked(LivingEntity entity) {
        locked = entity;
        if (entity != null) TargetHud.setTarget(entity);
    }

    // ---------- проверка цели ----------

    /** Можно ли считать существо целью: друзья, своя команда и боты исключаются. */
    public static boolean valid(ClientPlayerEntity self, LivingEntity entity, boolean players, boolean hostile, boolean passive) {
        if (entity == self || !entity.isAlive() || entity instanceof ArmorStandEntity) return false;
        if (entity instanceof PlayerEntity other) {
            if (Friends.protects(other) || Teams.protects(self, other) || AntiBot.isBot(other)) return false;
            return players && !other.isSpectator();
        }
        if (entity instanceof Monster) return hostile;
        return passive;
    }

    public static double distanceToBox(Vec3d point, Box box) {
        double x = MathHelper.clamp(point.x, box.minX, box.maxX);
        double y = MathHelper.clamp(point.y, box.minY, box.maxY);
        double z = MathHelper.clamp(point.z, box.minZ, box.maxZ);
        return point.distanceTo(new Vec3d(x, y, z));
    }

    /** Углы {поворот, наклон}, чтобы смотреть из точки eye на точку to. */
    public static float[] anglesTo(Vec3d eye, Vec3d to) {
        double dx = to.x - eye.x;
        double dy = to.y - eye.y;
        double dz = to.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        return new float[]{
                (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0),
                (float) -Math.toDegrees(Math.atan2(dy, horizontal))
        };
    }

    /** На сколько градусов точка to отклонена от текущего прицела. */
    public static double angleTo(ClientPlayerEntity player, Vec3d to) {
        float[] a = anglesTo(player.getEyePos(), to);
        double yaw = Math.abs(MathHelper.wrapDegrees(a[0] - player.getYaw()));
        double pitch = Math.abs(a[1] - player.getPitch());
        return Math.sqrt(yaw * yaw + pitch * pitch);
    }

    // ---------- условия удара ----------

    /** Общие условия удара: ХитСелект и Криты. Вызывается перед каждым автоматическим ударом. */
    public static boolean allow(MinecraftClient mc, ClientPlayerEntity player, LivingEntity target) {
        return HitSelect.check(player, target) && Criticals.check(mc, player);
    }

    /** Вызывается из MoonBn при каждом ударе игрока: запускает W-тап, S-тап, сброс спринта и звуки. */
    public static void afterAttack(LivingEntity target) {
        WTap.onAttack();
        STap.onAttack();
        SprintReset.onAttack();
        HitSound.onAttack(target);
        KillEffect.watch(target);
    }

    // ---------- временное нажатие клавиш ----------

    /** Через wait тиков на ticks тиков принудительно задаёт состояние клавиши, потом возвращает реальное. */
    public static void hold(KeyBinding key, boolean value, int wait, int ticks) {
        Hold h = new Hold();
        h.key = key;
        h.value = value;
        h.wait = wait;
        h.ticks = ticks;
        HOLDS.add(h);
    }

    /** Вызывается каждый тик из MoonBn. */
    public static void tickHolds(MinecraftClient mc) {
        if (HOLDS.isEmpty()) return;
        Iterator<Hold> it = HOLDS.iterator();
        while (it.hasNext()) {
            Hold h = it.next();
            if (h.wait > 0) {
                h.wait--;
            } else if (h.ticks > 0) {
                h.key.setPressed(h.value);
                h.ticks--;
            } else {
                h.key.setPressed(physicallyDown(mc, h.key));
                it.remove();
            }
        }
    }

    private static boolean physicallyDown(MinecraftClient mc, KeyBinding key) {
        InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(key);
        long handle = mc.getWindow().getHandle();
        if (bound.getCategory() == InputUtil.Type.KEYSYM) return org.lwjgl.glfw.GLFW.glfwGetKey(handle, bound.getCode()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        if (bound.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, bound.getCode()) == GLFW.GLFW_PRESS;
        }
        return false;
    }

    static <T> T feature(String id, Class<T> type) {
        Object f = FeatureManager.get(id);
        return type.isInstance(f) ? type.cast(f) : null;
    }
}
