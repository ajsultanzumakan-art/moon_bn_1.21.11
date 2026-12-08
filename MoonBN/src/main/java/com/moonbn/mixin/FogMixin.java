package com.moonbn.mixin;

import com.moonbn.module.impl.LowFog;
import com.moonbn.module.impl.NoFog;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.util.math.RenderTickCounter;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Управление туманом. Если метод не найден в этой версии, миксин просто не сработает. */
@Mixin(FogRenderer.class)
public abstract class FogMixin {
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true, require = 0)
    private static Vector4f moonbn$fog(Camera camera, int viewDistance, RenderTickCounter renderTickCounter, float float2, ClientWorld clientWorld, CallbackInfoReturnable<Vector4f> cir) {
        if (NoFog.active()) {
            cir.setReturnValue(new Vector4f(0, 0, 0, 0));
            cir.cancel();
        } else if (LowFog.active()) {
            cir.cancel();
        }
        return null;
    }
}
