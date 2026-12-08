package com.moonbn.mixin;

import com.moonbn.module.impl.LowFog;
import com.moonbn.module.impl.NoFog;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.util.math.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.util.math.RenderTickCounter;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(FogRenderer.class)
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true, require = 0)
    private static Vector4f moonbn$fog(Camera camera, int viewDistance, RenderTickCounter renderTickCounter, float p_151901_, ClientWorld p_151902_, float p_151903_, CallbackInfoReturnable<Vector4f> cir) {
        if (NoFog.active()) {
            cir.setReturnValue(new Vector4f(0, 0, 0, 0));
            cir.cancel();
        } else if (LowFog.active()) {
            cir.cancel();
        }
        return null;
    }