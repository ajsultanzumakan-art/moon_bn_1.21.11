package com.moonbn.mixin;

import com.moonbn.module.impl.Freecam;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Свободная камера: клавиши движения не двигают самого игрока. */
@Mixin(KeyBinding.class)
public abstract class KeyBindingMixin {
    @Inject(method = "isPressed", at = @At("HEAD"), cancellable = true, require = 0)
    private void moonbn$pressed(CallbackInfoReturnable<Boolean> cir) {
        if (Freecam.isActive() && Freecam.isMovementKey((KeyBinding) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
