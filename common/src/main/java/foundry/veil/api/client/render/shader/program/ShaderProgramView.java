package foundry.veil.api.client.render.shader.program;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.api.client.render.shader.uniform.UniformView;
import foundry.veil.ext.AbstractTextureExtension;
import foundry.veil.impl.client.render.shader.program.ShaderProgramImpl;
import foundry.veil.port.NativeRenderTargets;
import net.minecraft.client.renderer.texture.AbstractTexture;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import static org.lwjgl.opengl.GL11C.GL_TEXTURE_2D;

/** A borrowed external-program view; native game pipelines retain their own GlProgram objects. */
public class ShaderProgramView implements AutoCloseable {
    private final ShaderProgram program;
    private final Map<String,UniformView> uniforms=new HashMap<>();
    public volatile UniformView MODEL_VIEW_MATRIX,PROJECTION_MATRIX,TEXTURE_MATRIX,SCREEN_SIZE,COLOR_MODULATOR,
            LIGHT0_DIRECTION,LIGHT1_DIRECTION,FOG_START,FOG_END,FOG_COLOR,FOG_SHAPE,LINE_WIDTH,GAME_TIME,CHUNK_OFFSET;
    public ShaderProgramView(ShaderProgram program) {this.program=program;refreshDefaults();}
    public ShaderProgram program() {return program;}
    public int getId() {return program.getProgram();}
    public String getName() {return program.getName().toString();}
    public VertexFormat getVertexFormat() {var format=program.getFormat();return format==null?DefaultVertexFormat.EMPTY:format;}
    public @Nullable UniformView getUniform(String name) {
        if(!program.hasUniform(name))return null;
        return uniforms.computeIfAbsent(name,key->new ShaderProgramImpl.UniformWrapper(key,()->program.getUniform(key)));
    }
    public void refreshDefaults() {
        MODEL_VIEW_MATRIX=getUniform("ModelViewMat");PROJECTION_MATRIX=getUniform("ProjMat");TEXTURE_MATRIX=getUniform("TextureMat");
        SCREEN_SIZE=getUniform("ScreenSize");COLOR_MODULATOR=getUniform("ColorModulator");LIGHT0_DIRECTION=getUniform("Light0_Direction");LIGHT1_DIRECTION=getUniform("Light1_Direction");
        FOG_START=getUniform("FogStart");FOG_END=getUniform("FogEnd");FOG_COLOR=getUniform("FogColor");FOG_SHAPE=getUniform("FogShape");
        LINE_WIDTH=getUniform("LineWidth");GAME_TIME=getUniform("GameTime");CHUNK_OFFSET=getUniform("ChunkOffset");
    }
    public void setDefaultUniforms(VertexFormat.Mode mode,Matrix4fc modelView,Matrix4fc projection) {
        program.setDefaultUniforms(mode,modelView,projection);
    }
    /** Compatibility overload: native global uniforms now supply the framebuffer dimensions. */
    public void setDefaultUniforms(VertexFormat.Mode mode,org.joml.Matrix4f modelView,org.joml.Matrix4f projection,com.mojang.blaze3d.platform.Window window) {
        setDefaultUniforms(mode,modelView,projection);
    }
    public void setSampler(String name,Object value) {
        int target=GL_TEXTURE_2D,id;
        if(value instanceof foundry.veil.api.client.render.framebuffer.AdvancedFboTextureAttachment attachment){target=attachment.getTextureTarget();id=attachment.getId();}
        else if(value instanceof RenderTarget renderTarget)id=NativeRenderTargets.colorTexture(renderTarget);
        else if(value instanceof AbstractTexture texture){target=((AbstractTextureExtension)texture).getTextureTarget();id=AbstractTextureExtension.textureId(texture);}
        else if(value instanceof GpuTextureView view){id=NativeRenderTargets.textureId(view.texture());if((view.texture().usage()&GpuTexture.USAGE_CUBEMAP_COMPATIBLE)!=0)target=org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP;}
        else if(value instanceof GpuTexture texture){id=NativeRenderTargets.textureId(texture);if((texture.usage()&GpuTexture.USAGE_CUBEMAP_COMPATIBLE)!=0)target=org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP;}
        else if(value instanceof Integer raw)id=raw;
        else return;
        if(id==0)program.removeTexture(name);else program.setTexture(name,target,id);
    }
    public void apply() {program.bind();program.bindSamplers(0);}
    public void clear() {ShaderProgram.unbind();}
    /** The owner controls linking and destruction; this view owns no GL resources. */
    @Override public void close() { }
}
