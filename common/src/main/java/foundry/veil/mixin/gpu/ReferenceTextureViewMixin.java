package foundry.veil.mixin.gpu;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.opengl.GlTextureView;
import foundry.veil.port.ReferenceTexture;
import foundry.veil.port.TextureReferenceAccess;
import foundry.veil.mixin.gpu.accessor.TextureViewStorageAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=GlTextureView.class,remap=false)
public abstract class ReferenceTextureViewMixin {
    @ModifyReturnValue(method="texture()Lcom/mojang/blaze3d/opengl/GlTexture;",at=@At("RETURN"))
    private GlTexture veil$coherent(GlTexture texture){TextureReferenceAccess.read(texture);return texture;}
    @ModifyReturnValue(method="isClosed",at=@At("RETURN"))
    private boolean veil$ownerClosed(boolean closed){var texture=((TextureViewStorageAccessor)this).veil$storage();return closed || texture instanceof ReferenceTexture && texture.isClosed();}
    @WrapMethod(method="close")
    private void veil$closeMetadata(Operation<Void> original){TextureReferenceAccess.closing(()->original.call());}
}
