package pl.aurora.client.mixin;

import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.RenderModules;

/** NoHurtCam – brak trzęsienia kamery po obrażeniach */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void aurora$noHurtCam(CallbackInfo ci) {
        if (ModuleManager.on(RenderModules.NoHurtCam.class)) ci.cancel();
    }
}
