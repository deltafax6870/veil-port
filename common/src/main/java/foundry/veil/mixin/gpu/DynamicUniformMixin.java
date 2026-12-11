package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicUniforms;
import foundry.veil.port.NativeUniformState;
import org.joml.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(DynamicUniforms.class)
public abstract class DynamicUniformMixin {
    @Inject(method="writeTransform",at=@At("RETURN"))
    private void veil$capture(Matrix4fc model,Vector4fc color,Vector3fc offset,Matrix4fc texture,CallbackInfoReturnable<GpuBufferSlice> cir){NativeUniformState.dynamic(cir.getReturnValue(),model,color,offset,texture);}
    @Inject(method="writeTransforms",at=@At("RETURN"))
    private void veil$captureBatch(DynamicUniforms.Transform[] values,CallbackInfoReturnable<GpuBufferSlice[]> cir){
        var slices=cir.getReturnValue();for(int i=0;i<values.length;i++){var value=values[i];NativeUniformState.dynamic(slices[i],value.modelView(),value.colorModulator(),value.modelOffset(),value.textureMatrix());}
    }
    @Inject(method="writeChunkSections",at=@At("RETURN"))
    private void veil$captureChunks(DynamicUniforms.ChunkSectionInfo[] values,CallbackInfoReturnable<GpuBufferSlice[]> cir){
        var slices=cir.getReturnValue();for(int i=0;i<values.length;i++){
            var value=values[i];NativeUniformState.dynamic(slices[i],value.modelView(),new Vector4f(1),new Vector3f(value.x(),value.y(),value.z()),new Matrix4f());
        }
    }
}
