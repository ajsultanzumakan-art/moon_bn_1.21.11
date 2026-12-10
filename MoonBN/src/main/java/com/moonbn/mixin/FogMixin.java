package com.moonbn.mixin;

import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Убирает туман в ясную погоду (нет дождя/грозы) и делает его прозрачным в плохую.
 */
@Mixin(FogRenderer.class)
public abstract class FogMixin {

    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true, require = 0)
    private static void moonbn$fog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, Vector4f fogColor, CallbackInfo ci) {
        if (!thickFog) {
            fogColor.set(0.0f, 0.0f, 0.0f, 0.0f);
            ci.cancel();
        }
    }
}