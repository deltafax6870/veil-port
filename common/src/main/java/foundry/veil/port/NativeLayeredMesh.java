package foundry.veil.port;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.mixin.gpu.accessor.RenderSetupAccessor;
import foundry.veil.mixin.gpu.accessor.RenderTypeSetupAccessor;
import net.minecraft.client.renderer.rendertype.RenderType;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Uploads geometry once and draws each native render layer before releasing its CPU storage. */
public final class NativeLayeredMesh {
    private NativeLayeredMesh() {}
    public static void draw(MeshData mesh, List<RenderType> layers) {
        RenderSystem.assertOnRenderThread();
        try (mesh) {
            if(layers.isEmpty()) throw new IllegalArgumentException("At least one render layer is required");
            var draw=mesh.drawState();
            for(var layer:layers) {
                if(!draw.format().equals(layer.format()) || draw.mode()!=layer.mode()) {
                    throw new IllegalArgumentException("Layer format and primitive mode must match the mesh");
                }
            }
            if(draw.indexCount()==0) return;
            GpuBuffer vertices=draw.format().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            GpuBuffer indices;
            VertexFormat.IndexType indexType;
            if(mesh.indexBuffer()!=null) {
                indices=draw.format().uploadImmediateIndexBuffer(mesh.indexBuffer());
                indexType=draw.indexType();
            } else {
                var sequential=RenderSystem.getSequentialBuffer(draw.mode());
                indices=sequential.getBuffer(draw.indexCount());indexType=sequential.type();
            }
            for(var layer:layers)try(var scope=NativeDrawStates.enter(layer)){drawLayer(layer,vertices,indices,indexType,draw.indexCount());}
        }
    }
    private static void drawLayer(RenderType layer,GpuBuffer vertices,GpuBuffer indices,VertexFormat.IndexType indexType,int count) {
        var setup=((RenderTypeSetupAccessor)layer).veil$getSetup();
        var access=(RenderSetupAccessor)(Object)setup;
        var matrices=RenderSystem.getModelViewStack();
        var modifier=access.veil$getLayeringTransform().getModifier();
        if(modifier!=null) matrices.pushMatrix();
        try {
            if(modifier!=null) modifier.accept(matrices);
            var dynamic=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),new Vector4f(1,1,1,1),new Vector3f(),access.veil$getTextureTransform().getMatrix());
            var textures=setup.getTextures();
            RenderTarget target=layer.outputTarget().getRenderTarget();
            var color=RenderSystem.outputColorTextureOverride!=null?RenderSystem.outputColorTextureOverride:target.getColorTextureView();
            var depth=target.useDepth?(RenderSystem.outputDepthTextureOverride!=null?RenderSystem.outputDepthTextureOverride:target.getDepthTextureView()):null;
            try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Veil layered mesh",color,OptionalInt.empty(),depth,OptionalDouble.empty())) {
                pass.setPipeline(layer.pipeline());
                var scissor=RenderSystem.getScissorStateForRenderTypeDraws();
                if(scissor.enabled()) pass.enableScissor(scissor.x(),scissor.y(),scissor.width(),scissor.height());
                RenderSystem.bindDefaultUniforms(pass);pass.setUniform("DynamicTransforms",dynamic);
                pass.setVertexBuffer(0,vertices);pass.setIndexBuffer(indices,indexType);
                for(var entry:textures.entrySet()) pass.bindTexture(entry.getKey(),entry.getValue().textureView(),entry.getValue().sampler());
                pass.drawIndexed(0,0,count,1);
            }
        } finally {
            if(modifier!=null) matrices.popMatrix();
        }
    }
}
