package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.opengl.GlStateManager;
import foundry.veil.port.NativeStencilMaskState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=GlStateManager.class,remap=false)
public abstract class GlStencilMaskMixin {
    @Inject(method="_stencilMask",at=@At("HEAD"))
    private static void veil$refreshSeparateMasks(int mask, CallbackInfo ci) { NativeStencilMaskState.refresh(mask); }
}
