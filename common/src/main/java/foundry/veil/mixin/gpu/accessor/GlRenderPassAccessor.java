package foundry.veil.mixin.gpu.accessor;
import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import java.util.HashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(value=GlRenderPass.class,remap=false)
public interface GlRenderPassAccessor {
    @Accessor("pipeline") GlRenderPipeline veil$getPipeline();
    @Accessor("samplers") HashMap<String,GlRenderPass.TextureViewAndSampler> veil$getSamplers();
    @Accessor("uniforms") HashMap<String,GpuBufferSlice> veil$getUniforms();
}
