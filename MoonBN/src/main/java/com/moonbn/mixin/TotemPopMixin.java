package com.moonbn.mixin;

import com.moonbn.module.impl.TotemCounter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Сигнал сервера «у сущности сработал тотем» (статус 35) для Totem Counter. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class TotemPopMixin {
    @Inject(method = "onEntityStatus", at = @At("HEAD"), require = 0)
    private void moonbn$status(EntityStatusS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (packet.getStatus() != 35 || mc.world == null || !mc.isOnThread()) return;
        Entity e = packet.getEntity(mc.world);
        if (e != null) TotemCounter.onPop(e);
    }
}
