package foundry.veil.port;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import foundry.veil.mixin.gpu.accessor.GlRenderPassAccessor;
import java.util.Map;

/** Actual native per-draw state, after batched buffer uploads have been selected. */
public record NativeDrawContext(GlRenderPass pass) {
    public RenderPipeline pipeline(){return ((GlRenderPassAccessor)pass).veil$getPipeline().info();}
    public Map<String,GpuBufferSlice> uniforms(){return java.util.Collections.unmodifiableMap(((GlRenderPassAccessor)pass).veil$getUniforms());}
    public Map<String,GlRenderPass.TextureViewAndSampler> samplers(){return java.util.Collections.unmodifiableMap(((GlRenderPassAccessor)pass).veil$getSamplers());}
    public void withUniforms(Runnable action) {
        var declarations = pipeline().getUniforms();
        boolean chunk = false;
        for (int i = 0; i < declarations.size(); i++) {
            if (declarations.get(i).name().equals("ChunkSection")) {
                chunk = true;
                break;
            }
        }
        // This private binding scope only reads the native map. Keep the public
        // accessors read-only without allocating another wrapper on every draw.
        NativeUniformState.withBindings(((GlRenderPassAccessor) pass).veil$getUniforms(), chunk, action);
    }
}
