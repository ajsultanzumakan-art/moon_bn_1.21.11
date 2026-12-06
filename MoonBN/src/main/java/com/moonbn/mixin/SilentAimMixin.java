package com.moonbn.mixin;

import com.moonbn.module.impl.SilentAim;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Silent Aim: перехватывает обычный удар (левая кнопка) и, если модуль включён и есть цель
 * в радиусе/углу обзора, перенаправляет удар на неё. Камера не двигается.
 * require = 0: если сигнатура doAttack изменится в другой версии, миксин молча пропустится
 * (модуль останется, но перенаправление работать не будет).
 */
@Mixin(MinecraftClient.class)
public abstract class SilentAimMixin {
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true, require = 0)
    private void moonbn$silentAim(CallbackInfoReturnable<Boolean> cir) {
        if (SilentAim.tryRedirect((MinecraftClient) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
