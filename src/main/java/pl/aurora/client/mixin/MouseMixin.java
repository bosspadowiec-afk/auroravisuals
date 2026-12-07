package pl.aurora.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.aurora.client.modules.HudModules;

/** licznik CPS */
@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void aurora$cps(CallbackInfo ci, @Local(ordinal = 0, argsOnly = true) int button, @Local(ordinal = 1, argsOnly = true) int action) {
        if (action == 1 && MinecraftClient.getInstance().currentScreen == null) HudModules.Cps.click(button);
    }
}
