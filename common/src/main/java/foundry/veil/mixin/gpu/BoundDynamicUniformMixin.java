package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import foundry.veil.port.NativeUniformState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=RenderPass.class,remap=false)
public abstract class BoundDynamicUniformMixin {
    @Inject(method="setUniform(Ljava/lang/String;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V",at=@At("RETURN"))
    private void veil$capture(String name,GpuBufferSlice slice,CallbackInfo ci){if(name.equals("DynamicTransforms"))NativeUniformState.bindDynamic(slice);else if(name.equals("ChunkSection"))NativeUniformState.bindChunk(slice);}
}
