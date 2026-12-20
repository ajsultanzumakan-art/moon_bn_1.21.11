package com.moonbn.mixin;

import com.moonbn.module.impl.SilentAim;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Silent Aim Mixin.
 * <p>
 * Перехватывает {@code MinecraftClient.doAttack} (удар левой кнопкой).
 * <ul>
 *   <li>Режим "silent" (или F1 в "auto"): удар перенаправляется через {@code aimThroughSilentAim},
 *       углы камеры/взгляда НЕ меняются.</li>
 *   <li>Режим "rotate" (или F5 в "auto"): игрок реально поворачивается к цели через
 *       {@code rotateToTarget} (yaw/pitch), камера не перемещается принудительно.</li>
 * </ul>
 */
@Mixin(MinecraftClient.class)
public abstract class SilentAimMixin {

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true, require = 0)
    private void moonbn$silentAim(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        if (mc.player == null || mc.world == null) return;

        SilentAim silent = SilentAim.get();
        if (silent == null || !silent.isEnabled()) return;

        if (silent.shouldRotate(mc)) {
            // F5-поведение: игрок реально поворачивается к цели
            if (silent.rotateToTarget(mc)) {
                cir.setReturnValue(true);
            }
        } else {
            // F1-поведение: удар перенаправляется без изменения углов камеры
            if (silent.aimThroughSilentAim(mc)) {
                cir.setReturnValue(true);
            }
        }
    }
}
