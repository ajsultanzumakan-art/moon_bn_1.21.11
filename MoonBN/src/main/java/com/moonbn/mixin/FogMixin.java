package com.moonbn.mixin;

import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Убирает туман в ясную погоду (нет дождя/грозы) и делает его прозрачным в плохую.
 */
@Mixin(net.minecraft.client.render.FogRenderer.class)
public abstract class FogMixin {

    @Inject(
        method = "applyFog",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void moonbn$fog(
        Camera camera,
        int mode,
        net.minecraft.client.render.FogShape fogShape,
        float viewDistance,
        net.minecraft.client.render.fog.FogParameters fogParameters,
        CallbackInfoReturnable<org.joml.Matrix4f> cir
    ) {
        // mode 0 = обычный туман, mode 1 = вода, mode 2 = лава и т.д.
        // Если это обычный туман (не вода/лава), делаем его прозрачным
        if (mode == 0) {
            fogParameters.color.set(0.0f, 0.0f, 0.0f, 0.0f);
            fogParameters.start = viewDistance;
            fogParameters.end = viewDistance;
            cir.setReturnValue(new org.joml.Matrix4f());
        }
    }
}