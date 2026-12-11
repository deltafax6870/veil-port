package foundry.veil.mixin.gpu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.textures.GpuTexture;
import foundry.veil.port.StencilClearScope;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(targets="com.mojang.blaze3d.opengl.GlCommandEncoder",remap=false)
public abstract class StencilClearMixin {
    @WrapMethod(method="clearStencilTexture")
    private void veil$fullStencilClear(GpuTexture texture,int value,Operation<Void> original){try(var scope=StencilClearScope.open()){original.call(texture,value);}}
}
