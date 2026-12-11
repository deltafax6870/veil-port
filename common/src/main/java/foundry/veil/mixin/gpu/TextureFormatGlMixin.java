package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.textures.TextureFormat;
import foundry.veil.port.NativeTextureFormats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=GlConst.class,remap=false)
public abstract class TextureFormatGlMixin {
    @Inject(method="toGlInternalId(Lcom/mojang/blaze3d/textures/TextureFormat;)I",at=@At("HEAD"),cancellable=true)
    private static void veil$internal(TextureFormat value,CallbackInfoReturnable<Integer> cir){var info=NativeTextureFormats.info(value);if(info!=null)cir.setReturnValue(info.internal());}
    @Inject(method="toGlExternalId(Lcom/mojang/blaze3d/textures/TextureFormat;)I",at=@At("HEAD"),cancellable=true)
    private static void veil$external(TextureFormat value,CallbackInfoReturnable<Integer> cir){var info=NativeTextureFormats.info(value);if(info!=null)cir.setReturnValue(info.external());}
    @Inject(method="toGlType(Lcom/mojang/blaze3d/textures/TextureFormat;)I",at=@At("HEAD"),cancellable=true)
    private static void veil$type(TextureFormat value,CallbackInfoReturnable<Integer> cir){var info=NativeTextureFormats.info(value);if(info!=null)cir.setReturnValue(info.type());}
}
