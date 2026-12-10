import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.client.render.FogRenderer.class)
@Inject(method = "applyFog", at = @At("HEAD"), cancellable = true)
public void moonbn$fog(Camera camera, Object arg2, float arg3, Object arg4, CallbackInfoReturnable<?> cir) {
    // Логика отключения тумана будет здесь
}