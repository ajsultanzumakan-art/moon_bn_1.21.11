package com.moonbn.mixin;

import com.moonbn.module.impl.LowFog;
import com.moonbn.module.impl.NoFog;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.BackgroundRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Управление туманом. Если метод не найден в этой версии, миксин просто не сработает. */
@Mixin(BackgroundRenderer.class)
public abstract class FogMixin {
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true, require = 0)
    private static void moonbn$fog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo ci) {
        if (NoFog.active()) {
            ci.cancel();
        } else if (LowFog.active()) {
            ci.cancel();
        }
    }
}
