package com.moonbn.mixin;

import com.moonbn.module.impl.LowFog;
import com.moonbn.module.impl.NoFog;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class FogMixin {

    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true, require = 0)
    private static Vector4f moonbn$fog(Camera camera, int viewDistance, RenderTickCounter renderTickCounter, float float2, ClientWorld clientWorld, CallbackInfoReturnable<Vector4f> cir) {
        if (!clientWorld.isRaining() && !clientWorld.isThundering()) {
            cir.setReturnValue(new Vector4f(0.0f, 0.0f, 0.0f, 0.0f));
            cir.cancel();
        } else {
            float alpha = 0.0f;
            if (float2 > 0.0f) {
                alpha = 1.0f - (float2 / 1000.0f);
            }
            Vector4f fogColor = new Vector4f(1.0f, 1.0f, 1.0f, alpha);
            cir.setReturnValue(fogColor);
        }
        return new Vector4f(0.0f, 0.0f, 0.0f, 0.0f);
    }
}