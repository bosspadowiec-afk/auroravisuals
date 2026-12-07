package pl.aurora.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.RenderModules;

/** ViewModel – przesunięcie i skala rąk */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Unique private boolean aurora$pushed;

    @Inject(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At("HEAD"))
    private void aurora$viewModelStart(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices) {
        RenderModules.ViewModel vm = ModuleManager.get(RenderModules.ViewModel.class);
        aurora$pushed = vm != null && vm.isEnabled();
        if (!aurora$pushed) return;
        matrices.push();
        matrices.translate(vm.x.get(), vm.y.get(), vm.z.get());
        float s = vm.scale.f();
        matrices.scale(s, s, s);
    }

    @Inject(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At("RETURN"))
    private void aurora$viewModelEnd(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices) {
        if (aurora$pushed) { matrices.pop(); aurora$pushed = false; }
    }
}
