package foundry.veil.mixin.gpu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.buffers.GpuBuffer;
import foundry.veil.port.PixelPackScope;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(targets="com.mojang.blaze3d.opengl.GlCommandEncoder",remap=false)
public abstract class TextureReadbackMixin {
    @WrapMethod(method="copyTextureToBuffer(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/buffers/GpuBuffer;JLjava/lang/Runnable;IIIII)V")
    private void veil$tightPack(GpuTexture source,GpuBuffer target,long offset,Runnable callback,int mip,int x,int y,int width,int height,Operation<Void> original){
        try(var scope=PixelPackScope.open()){original.call(source,target,offset,callback,mip,x,y,width,height);}
    }
}
