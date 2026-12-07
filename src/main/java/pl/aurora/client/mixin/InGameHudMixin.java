package pl.aurora.client.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.RenderModules;

/** ukrywa celownik vanilla, gdy włączony jest własny */
@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void aurora$crosshair(CallbackInfo ci) {
        if (ModuleManager.on(RenderModules.Crosshair.class)) ci.cancel();
    }
}
