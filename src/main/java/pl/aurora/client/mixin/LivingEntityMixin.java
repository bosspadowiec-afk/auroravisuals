package pl.aurora.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.RenderModules;

/** SlowSwing – wolniejsza animacja machania (tylko twoja postać) */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
    private void aurora$slowSwing(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        RenderModules.SlowSwing s = ModuleManager.get(RenderModules.SlowSwing.class);
        if (s != null && s.isEnabled()) cir.setReturnValue(Math.round(cir.getReturnValue() * s.slow.f()));
    }
}
