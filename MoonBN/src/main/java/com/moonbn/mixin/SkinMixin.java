package com.moonbn.mixin;

import com.moonbn.module.impl.SkinChanger;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Смена скина: подменяет текстуры игрока, не называя тип SkinTextures (его пакет менялся между версиями). */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class SkinMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void moonbn$skin(CallbackInfoReturnable cir) {
        Object replaced = SkinChanger.replace((AbstractClientPlayerEntity) (Object) this);
        if (replaced != null) cir.setReturnValue(replaced);
    }
}
