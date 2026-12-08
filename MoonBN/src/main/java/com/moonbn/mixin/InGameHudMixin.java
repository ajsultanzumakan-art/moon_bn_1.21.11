package com.moonbn.mixin;

import com.moonbn.module.impl.Crosshair;
import com.moonbn.module.impl.LowFire;
import com.moonbn.module.impl.NoFire;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Свой прицел и огонь: скрываем обычные. Если метод не найден в этой версии, миксин просто не сработает. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true, require = 0)
    private void moonbn$crosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (Crosshair.hidesVanilla()) ci.cancel();
    }

    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void moonbn$fire(DrawContext context, CallbackInfo ci) {
        if (NoFire.hides()) {
            ci.cancel();
        } else if (LowFire.active()) {
            ci.cancel();
            int w = context.getScaledWindowWidth();
            int h = context.getScaledWindowHeight();
            context.fill(0, 0, w, h, 0x2EFF0000);
        }
    }
}
