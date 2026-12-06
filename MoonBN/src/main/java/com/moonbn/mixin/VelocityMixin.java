package com.moonbn.mixin;

import com.moonbn.module.impl.Velocity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Антиоткидывание: запоминает скорость до пакета и смягчает её изменение после. Только в основном потоке. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class VelocityMixin {
    @Inject(method = "onEntityVelocityUpdate", at = @At("HEAD"), require = 0)
    private void moonbn$before(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        if (MinecraftClient.getInstance().isOnThread()) Velocity.beforePacket();
    }

    @Inject(method = "onEntityVelocityUpdate", at = @At("TAIL"), require = 0)
    private void moonbn$after(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        if (MinecraftClient.getInstance().isOnThread()) Velocity.afterPacket();
    }
}
