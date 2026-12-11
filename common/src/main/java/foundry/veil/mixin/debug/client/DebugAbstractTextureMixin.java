package foundry.veil.mixin.debug.client;
import com.mojang.blaze3d.textures.*;
import foundry.veil.port.NativeTextureLabels;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractTexture.class)
public abstract class DebugAbstractTextureMixin {
    @Inject(method="getTexture",at=@At("RETURN")) private void veil$storageLabel(CallbackInfoReturnable<GpuTexture> cir){NativeTextureLabels.ready((AbstractTexture)(Object)this,cir.getReturnValue());}
    @Inject(method="getTextureView",at=@At("RETURN")) private void veil$viewLabel(CallbackInfoReturnable<GpuTextureView> cir){NativeTextureLabels.ready((AbstractTexture)(Object)this,cir.getReturnValue().texture());}
}
