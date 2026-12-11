package foundry.veil.mixin.gpu;

import com.mojang.blaze3d.textures.TextureFormat;
import foundry.veil.port.NativeTextureFormats;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Extends the native non-exhaustive format set before enum switch tables are initialized. */
@Mixin(value=TextureFormat.class,remap=false)
public abstract class TextureFormatMixin {
    @Shadow @Final @Mutable private static TextureFormat[] $VALUES;
    @Invoker("<init>") private static TextureFormat veil$create(String name,int ordinal,int size){throw new AssertionError();}
    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void veil$extend(CallbackInfo ci){
        var entries=NativeTextureFormats.extensions();int start=$VALUES.length;
        var values=java.util.Arrays.copyOf($VALUES,start+entries.size());
        for(int i=0;i<entries.size();i++){var entry=entries.get(i);values[start+i]=veil$create(entry.name(),start+i,entry.pixelSize());}
        $VALUES=values;
    }
    @Inject(method="hasColorAspect",at=@At("HEAD"),cancellable=true)
    private void veil$color(CallbackInfoReturnable<Boolean> cir){var info=NativeTextureFormats.info((TextureFormat)(Object)this);if(info!=null)cir.setReturnValue(info.color());}
    @Inject(method="hasDepthAspect",at=@At("HEAD"),cancellable=true)
    private void veil$depth(CallbackInfoReturnable<Boolean> cir){var info=NativeTextureFormats.info((TextureFormat)(Object)this);if(info!=null)cir.setReturnValue(info.depth());}
    @Inject(method="hasStencilAspect",at=@At("HEAD"),cancellable=true)
    private void veil$stencil(CallbackInfoReturnable<Boolean> cir){var info=NativeTextureFormats.info((TextureFormat)(Object)this);if(info!=null)cir.setReturnValue(info.stencil());}
}
