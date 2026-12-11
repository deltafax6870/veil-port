package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlCommandEncoder;
import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.mixin.gpu.accessor.GpuDeviceAccessor;
import foundry.veil.mixin.gpu.accessor.RenderPassAccessor;
import foundry.veil.mixin.gpu.accessor.RenderSetupAccessor;
import foundry.veil.mixin.gpu.accessor.RenderTypeSetupAccessor;
import net.minecraft.client.renderer.rendertype.RenderType;
import java.util.Collections;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import org.joml.Vector3f;
import org.joml.Vector4f;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL20C.GL_CURRENT_PROGRAM;
import static org.lwjgl.opengl.GL30C.*;

/** Applies a real native pipeline to Veil-owned VAOs without a dummy geometry draw. */
public final class NativeRenderTypeScope implements AutoCloseable {
    private final int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
    private final int program=glGetInteger(GL_CURRENT_PROGRAM),vao=glGetInteger(GL_VERTEX_ARRAY_BINDING);
    private final java.util.function.Supplier<? extends foundry.veil.api.client.render.shader.program.ProgramHandle> previousSelection=ExternalProgramSelection.reference();
    private final int[] viewport=new int[4];
    private final NativeUniformState.TransformBinding previousDynamic=NativeUniformState.transformBinding();
    private final NativePipelineFlags flags=new NativePipelineFlags();
    private RenderPass pass;
    private NativeProgramBinding.Scope externalProgram,extraStates,typeScope;
    private boolean matrixPushed,closed;

    private NativeRenderTypeScope(RenderType type) {
        glGetIntegerv(GL_VIEWPORT,viewport);
        try {
            typeScope=NativeDrawStates.enter(type);
            var setup=((RenderTypeSetupAccessor)type).veil$getSetup();
            var access=(RenderSetupAccessor)(Object)setup;
            var modifier=access.veil$getLayeringTransform().getModifier();
            if(modifier!=null) {
                RenderSystem.getModelViewStack().pushMatrix();matrixPushed=true;
                modifier.accept(RenderSystem.getModelViewStack());
            }
            var dynamic=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),
                    new Vector4f(1,1,1,1),new Vector3f(),access.veil$getTextureTransform().getMatrix());
            var target=type.outputTarget().getRenderTarget();
            var color=RenderSystem.outputColorTextureOverride!=null?RenderSystem.outputColorTextureOverride:target.getColorTextureView();
            var depth=target.useDepth?(RenderSystem.outputDepthTextureOverride!=null?RenderSystem.outputDepthTextureOverride:target.getDepthTextureView()):null;
            pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Veil native VAO pipeline",color,OptionalInt.empty(),depth,OptionalDouble.empty());
            pass.setPipeline(type.pipeline());RenderSystem.bindDefaultUniforms(pass);pass.setUniform("DynamicTransforms",dynamic);
            for(var entry:setup.getTextures().entrySet()) pass.bindTexture(entry.getKey(),entry.getValue().textureView(),entry.getValue().sampler());
            var scissor=RenderSystem.getScissorStateForRenderTypeDraws();
            if(scissor.enabled())pass.enableScissor(scissor.x(),scissor.y(),scissor.width(),scissor.height());
            var backend=((GpuDeviceAccessor)RenderSystem.getDevice()).veil$getBackend();
            if(!(backend.createCommandEncoder() instanceof GlCommandEncoder encoder)
                    || !(((RenderPassAccessor)pass).veil$getBackend() instanceof GlRenderPass glPass))
                throw new UnsupportedOperationException("Veil VAO pipelines require an OpenGL renderer");
            org.lwjgl.opengl.GL20C.glBlendEquationSeparate(org.lwjgl.opengl.GL14C.GL_FUNC_ADD,org.lwjgl.opengl.GL14C.GL_FUNC_ADD);
            glCullFace(GL_BACK);
            if(!encoder.trySetup(glPass,Collections.emptyList())) throw new IllegalStateException("Cannot draw an invalid native pipeline");
            extraStates=NativeDrawStates.open(new NativeDrawContext(glPass));
            if(((foundry.veil.mixin.gpu.accessor.GlRenderPassAccessor)glPass).veil$getPipeline().program() instanceof BorrowedGlProgram borrowed)externalProgram=borrowed.open(new NativeDrawContext(glPass));
            NativeProgramDefaults.apply(glPass);
        } catch(Throwable failure) {
            try {close();}catch(Throwable cleanup){failure.addSuppressed(cleanup);}
            throw failure;
        }
    }
    public static NativeRenderTypeScope open(RenderType type) {
        RenderSystem.assertOnRenderThread();
        if(!(((GpuDeviceAccessor)RenderSystem.getDevice()).veil$getBackend().createCommandEncoder() instanceof GlCommandEncoder))
            throw new UnsupportedOperationException("Veil VAO pipelines require an OpenGL renderer");
        return new NativeRenderTypeScope(type);
    }
    @Override public void close() {
        RenderSystem.assertOnRenderThread();
        if(closed)return;closed=true;
        try {try{if(externalProgram!=null)externalProgram.close();}finally{try{if(extraStates!=null)extraStates.close();}finally{if(pass!=null)pass.close();}}}
        finally {
            if(matrixPushed)RenderSystem.getModelViewStack().popMatrix();
            GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
            GlStateManager._viewport(viewport[0],viewport[1],viewport[2],viewport[3]);
            glBindVertexArray(vao);
            flags.restore();
            NativeUniformState.restoreTransform(previousDynamic);
            ExternalProgramBinding.use(program);
            ExternalProgramSelection.set(previousSelection);
            if(typeScope!=null)typeScope.close();
        }
    }
}
