package pl.aurora.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.RenderModules;
import pl.aurora.client.util.Render2D;

/** tło menu głównego (TitleScreen ma własną panoramę) */
@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void aurora$background(CallbackInfo ci, @Local(argsOnly = true) DrawContext context) {
        RenderModules.MenuBackground bg = ModuleManager.get(RenderModules.MenuBackground.class);
        if (bg == null || !bg.isEnabled()) return;
        TitleScreen self = (TitleScreen) (Object) this;
        Render2D.background(context, self.width, self.height, bg.style.get());
        ci.cancel();
    }
}
