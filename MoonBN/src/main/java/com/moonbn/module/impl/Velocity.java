package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Антиоткидывание: уменьшает отбрасывание, которое присылает сервер. Отдельно по горизонтали и вертикали. */
public class Velocity extends Feature {
    private final NumberSetting horizontal = number("horizontal", "Horizontal knockback (%, 0 = none)", 60, 0, 100, 5);
    private final NumberSetting vertical = number("vertical", "Vertical knockback (%, 0 = none)", 100, 0, 100, 5);

    private Vec3d before;

    public Velocity() {
        super("velocity", "No Velocity",
                "Уменьшает отбрасывание при ударах и взрывах: отдельно по горизонтали и по вертикали (100% = как обычно, "
                        + "0% = совсем не отбрасывает). Работает только если сервер сам считает такое движение игрока.",
                Category.COMBAT);
    }

    /** Из миксина, до обработки пакета отбрасывания. */
    public static void beforePacket() {
        Velocity self = Combat.feature("velocity", Velocity.class);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (self == null || !self.isEnabled() || mc.player == null) return;
        self.before = mc.player.getVelocity();
    }

    /** Из миксина, после обработки пакета: смягчает изменение скорости. */
    public static void afterPacket() {
        Velocity self = Combat.feature("velocity", Velocity.class);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (self == null || !self.isEnabled() || mc.player == null || self.before == null) return;
        ClientPlayerEntity player = mc.player;
        Vec3d after = player.getVelocity();
        Vec3d was = self.before;
        self.before = null;
        if (after.equals(was)) return;

        double h = self.horizontal.get() / 100.0;
        double v = self.vertical.get() / 100.0;
        player.setVelocity(was.x + (after.x - was.x) * h, was.y + (after.y - was.y) * v, was.z + (after.z - was.z) * h);
    }
}
