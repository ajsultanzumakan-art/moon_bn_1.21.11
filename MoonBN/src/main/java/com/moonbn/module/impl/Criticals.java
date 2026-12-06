package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Криты: автоматический удар ждёт, пока ты летишь вниз (тогда он критический), и по желанию сам подпрыгивает.
 * Только настоящая механика игры, без подмены пакетов. Спринт на момент удара сбрасывается: с ним крита нет.
 */
public class Criticals extends Feature {
    private final BooleanSetting autoJump = bool("jump", "Подпрыгивать самому, если стоишь на земле", true);
    private final NumberSetting maxWait = number("maxwait", "Максимум ждать падения (тики), потом бить как есть", 14, 4, 30, 1);

    private int waited;

    public Criticals() {
        super("criticals", "Criticals",
                "Автоматические удары (КиллАура, ТаргетАура, ТриггерБот, Автокликер) ждут падения после прыжка и бьют критом. "
                        + "Может подпрыгивать сам. Если падения нет дольше заданного времени, бьёт как обычно.",
                Category.COMBAT);
    }

    public static boolean check(MinecraftClient mc, ClientPlayerEntity player) {
        Criticals self = Combat.feature("criticals", Criticals.class);
        if (self == null || !self.isEnabled()) return true;

        // в этих случаях крит невозможен, поэтому не задерживаем удар
        if (player.isTouchingWater() || player.isClimbing() || player.hasVehicle() || Util.isGliding(player)) return true;

        boolean falling = !player.isOnGround() && player.getVelocity().y < -0.02;
        if (falling) {
            if (player.isSprinting()) player.setSprinting(false);
            self.waited = 0;
            return true;
        }

        if (++self.waited > self.maxWait.getInt()) {
            self.waited = 0;
            return true;
        }
        if (player.isOnGround() && self.autoJump.get()) Combat.hold(mc.options.jumpKey, true, 0, 2);
        return false;
    }
}
