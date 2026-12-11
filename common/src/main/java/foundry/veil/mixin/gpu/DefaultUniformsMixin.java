package foundry.veil.mixin.gpu;

import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.mixin.gpu.accessor.GlRenderPassAccessor;
import foundry.veil.port.NativeUniformState;
import foundry.veil.port.NativeProgramDefaults;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="com.mojang.blaze3d.opengl.GlCommandEncoder",remap=false)
public abstract class DefaultUniformsMixin {
    @Inject(method="drawFromBuffers",at=@At("HEAD"))
    private void veil$defaults(GlRenderPass pass,int baseVertex,int firstIndex,int count,VertexFormat.IndexType indexType,
            GlRenderPipeline pipeline,int instances,CallbackInfo ci){NativeProgramDefaults.apply(pass);}
    @Inject(method="lambda$executeDrawMultiple$0",at=@At("HEAD"))
    private static void veil$batchUniform(GlRenderPass pass,String name,GpuBufferSlice slice,CallbackInfo ci){
        ((GlRenderPassAccessor)pass).veil$getUniforms().put(name,slice);
        if(name.equals("DynamicTransforms"))NativeUniformState.bindDynamic(slice);
        else if(name.equals("ChunkSection"))NativeUniformState.bindChunk(slice);
    }
}
