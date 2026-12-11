package portchecks.gpu;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.port.ExternalProgramBinding;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.system.MemoryStack;
import java.nio.file.*;
import java.util.OptionalInt;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL20C.*;
import static org.lwjgl.opengl.GL15C.glBindBuffer;
import static org.lwjgl.opengl.GL21C.*;

@Mod(value="veil_gpu_checks",dist=Dist.CLIENT)
public final class NativeProgramChecks {
    private static boolean started;
    private static int checks;
    private static final String VERTEX="#version 150\nvoid main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=vec4(p*2.0-1.0,0.0,1.0);}";
    private static final String GREEN="#version 150\nout vec4 Color;void main(){Color=vec4(0.0,1.0,0.0,1.0);}";
    public NativeProgramChecks() {NeoForge.EVENT_BUS.addListener(NativeProgramChecks::tick);}
    private static void check(boolean valid,String message) {checks++;if(!valid)throw new AssertionError(message);}
    private static void tick(ClientTickEvent.Post event) {
        var client=Minecraft.getInstance();
        if(started || client.getOverlay()!=null || client.screen==null) return;
        started=true;
        try {
            run();
            Files.writeString(Path.of("gpu-checks.passed"),"passed");
        } catch(Throwable failure) {throw new RuntimeException("Native program integration checks failed",failure);}
        finally {client.stop();}
    }
    private static int shader(int type,String source) {
        int id=glCreateShader(type);glShaderSource(id,source);glCompileShader(id);
        check(glGetShaderi(id,GL_COMPILE_STATUS)==GL_TRUE,glGetShaderInfoLog(id));return id;
    }
    private static int externalProgram() {
        int vertex=shader(GL_VERTEX_SHADER,VERTEX),fragment=shader(GL_FRAGMENT_SHADER,GREEN.replace("0.0,1.0,0.0,1.0","1.0,0.0,0.0,1.0"));
        int program=glCreateProgram();glAttachShader(program,vertex);glAttachShader(program,fragment);glLinkProgram(program);
        glDeleteShader(vertex);glDeleteShader(fragment);check(glGetProgrami(program,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(program));return program;
    }
    private static void green(GpuTexture texture) { color(texture,0,255,0); }
    private static void color(GpuTexture texture,int red,int green,int blue) {
        int binding=glGetInteger(GL_TEXTURE_BINDING_2D),packBuffer=glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING);
        int[] parameters={GL_PACK_ALIGNMENT,GL_PACK_ROW_LENGTH,GL_PACK_SKIP_PIXELS,GL_PACK_SKIP_ROWS};
        int[] previous=new int[parameters.length];for(int i=0;i<parameters.length;i++)previous[i]=glGetInteger(parameters[i]);
        try(var stack=MemoryStack.stackPush()) {
            glBindBuffer(GL_PIXEL_PACK_BUFFER,0);for(int i=0;i<parameters.length;i++)glPixelStorei(parameters[i],i==0?1:0);
            GlStateManager._bindTexture(((GlTexture)texture).glId());var bytes=stack.malloc(texture.getWidth(0)*texture.getHeight(0)*4);
            glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,bytes);
            check(Math.abs(Byte.toUnsignedInt(bytes.get(0))-red)<=1 && Math.abs(Byte.toUnsignedInt(bytes.get(1))-green)<=1 && Math.abs(Byte.toUnsignedInt(bytes.get(2))-blue)<=1,"Native draw output must retain the expected layer colors");
        } finally {
            GlStateManager._bindTexture(binding);for(int i=0;i<parameters.length;i++)glPixelStorei(parameters[i],previous[i]);glBindBuffer(GL_PIXEL_PACK_BUFFER,packBuffer);
        }
    }
    private static void indexBuffers() {
        var indices=RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        int previousVao=glGetInteger(org.lwjgl.opengl.GL30C.GL_VERTEX_ARRAY_BINDING);
        int previousCopy=glGetInteger(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER);
        int vao=org.lwjgl.opengl.GL30C.glGenVertexArrays();org.lwjgl.opengl.GL30C.glBindVertexArray(vao);
        try {
            var type=foundry.veil.port.NativeIndexBuffers.bind(indices,6);
            var old=indices.getBuffer(6);
            check(glGetInteger(org.lwjgl.opengl.GL15C.GL_ELEMENT_ARRAY_BUFFER_BINDING)==foundry.veil.port.NativeBufferHandles.id(old),"Native index allocation must bind to Veil's active VAO");
            int growTo=(int)(old.size()/type.bytes)+100000;
            var grown=indices.getBuffer(growTo);
            check(grown!=old && old.isClosed(),"Growing native index storage must close the superseded buffer owner");
            check(foundry.veil.port.NativeIndexBuffers.bind(indices,6)==VertexFormat.IndexType.INT,"Small Veil meshes must still use the native allocation's widened index type");
            check(glGetInteger(org.lwjgl.opengl.GL15C.GL_ELEMENT_ARRAY_BUFFER_BINDING)==foundry.veil.port.NativeBufferHandles.id(grown),"Rebinding must use the current native allocation");
            glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,foundry.veil.port.NativeBufferHandles.id(grown));
            int[] values=new int[6];org.lwjgl.opengl.GL15C.glGetBufferSubData(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,0,values);
            check(java.util.Arrays.equals(values,new int[]{0,1,2,2,3,0}),"Native sequential buffers must preserve the quad triangle order");
            try {foundry.veil.port.NativeBufferHandles.id(old);throw new AssertionError("Expected closed-buffer rejection");}catch(IllegalStateException expected){checks++;}
            foundry.veil.port.NativeIndexBuffers.bind(indices,0);
            check(glGetInteger(org.lwjgl.opengl.GL15C.GL_ELEMENT_ARRAY_BUFFER_BINDING)==0,"Empty index input must detach the element buffer without a zero-size native allocation");
            try {foundry.veil.port.NativeIndexBuffers.bind(indices,-1);throw new AssertionError("Expected negative-index rejection");}catch(IllegalArgumentException expected){checks++;}
        } finally {
            glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,previousCopy);org.lwjgl.opengl.GL30C.glBindVertexArray(previousVao);org.lwjgl.opengl.GL30C.glDeleteVertexArrays(vao);
        }
    }
    private static void framebuffers() {
        int read=glGetInteger(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
        var target=new com.mojang.blaze3d.pipeline.RenderTarget("Native framebuffer checks",true){};
        var colorOnly=new com.mojang.blaze3d.pipeline.RenderTarget("Native color-only checks",false){};
        int finalFbo=0;
        try {
            target.createBuffers(8,8);
            int fbo=foundry.veil.port.NativeRenderTargets.framebuffer(target);
            check(org.lwjgl.opengl.GL30C.glIsFramebuffer(fbo),"Render target lookup must return an actual native framebuffer");
            check(foundry.veil.port.NativeRenderTargets.framebuffer(target)==fbo,"Repeated lookup must reuse the texture-owned framebuffer cache");
            check(glGetInteger(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER_BINDING)==read && glGetInteger(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER_BINDING)==draw,"Looking up native framebuffer IDs must preserve caller bindings");
            GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,fbo);
            check(org.lwjgl.opengl.GL30C.glCheckFramebufferStatus(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER)==org.lwjgl.opengl.GL30C.GL_FRAMEBUFFER_COMPLETE,"Native color/depth framebuffer must be complete");
            check(org.lwjgl.opengl.GL30C.glGetFramebufferAttachmentParameteri(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,org.lwjgl.opengl.GL30C.GL_COLOR_ATTACHMENT0,org.lwjgl.opengl.GL30C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME)==foundry.veil.port.NativeRenderTargets.colorTexture(target),"Native color attachment IDs must match the owned texture");
            check(org.lwjgl.opengl.GL30C.glGetFramebufferAttachmentParameteri(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,org.lwjgl.opengl.GL30C.GL_DEPTH_ATTACHMENT,org.lwjgl.opengl.GL30C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME)==foundry.veil.port.NativeRenderTargets.depthTexture(target),"Native depth attachment IDs must match the owned texture");
            try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Native cached framebuffer",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),java.util.OptionalDouble.empty())) {
                check(glGetInteger(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER_BINDING)==fbo,"Native render passes must share the same framebuffer cache as Veil");
            }
            GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,read);GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER,draw);
            var oldColor=target.getColorTexture();target.resize(12,10);
            check(oldColor.isClosed(),"Render target resize must release its previous native texture owner");
            check(target.getColorTexture().getWidth(0)==12 && target.getColorTexture().getHeight(0)==10,"Framebuffer resize must preserve the new native texture dimensions");
            finalFbo=foundry.veil.port.NativeRenderTargets.framebuffer(target);
            GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,finalFbo);
            check(org.lwjgl.opengl.GL30C.glGetFramebufferAttachmentParameteri(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,org.lwjgl.opengl.GL30C.GL_COLOR_ATTACHMENT0,org.lwjgl.opengl.GL30C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME)==foundry.veil.port.NativeRenderTargets.colorTexture(target),"Resized framebuffers must attach the replacement texture");
            try {foundry.veil.port.NativeRenderTargets.textureId(oldColor);throw new AssertionError("Expected closed-texture rejection");}catch(IllegalStateException expected){checks++;}
            colorOnly.createBuffers(4,4);check(foundry.veil.port.NativeRenderTargets.depthTexture(colorOnly)==0,"Color-only render targets must expose no depth attachment");
            GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,foundry.veil.port.NativeRenderTargets.framebuffer(colorOnly));
            check(org.lwjgl.opengl.GL30C.glCheckFramebufferStatus(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER)==org.lwjgl.opengl.GL30C.GL_FRAMEBUFFER_COMPLETE,"Color-only native framebuffers must remain complete");
        } finally {
            GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER,read);GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER,draw);
            colorOnly.destroyBuffers();target.destroyBuffers();
        }
        check(finalFbo!=0 && !org.lwjgl.opengl.GL30C.glIsFramebuffer(finalFbo),"Native texture disposal must delete its cached framebuffer");
        try {foundry.veil.port.NativeRenderTargets.framebuffer(target);throw new AssertionError("Expected uninitialized-target rejection");}catch(IllegalStateException expected){checks++;}
    }
    private static void extendedNativeFormats() {
        check(TextureFormat.RGBA8.ordinal()==0 && com.mojang.blaze3d.opengl.GlConst.toGlInternalId(TextureFormat.RGBA8)==GL_RGBA8,"Extending formats must retain native enum identities and GL mappings");
        var device=RenderSystem.getDevice();
        var pipeline=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","native_hdr"))
                .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","native_hdr"))
                .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","native_hdr"))
                .withVertexFormat(DefaultVertexFormat.EMPTY,VertexFormat.Mode.TRIANGLES).withCull(false).build();
        String fragment="#version 150\nout vec4 Color;void main(){Color=vec4(4.0,2.0,0.5,1.0);}";
        check(device.precompilePipeline(pipeline,(id,type)->type==ShaderType.VERTEX?VERTEX:fragment).isValid(),"HDR test pipeline must compile");
        int previousTexture=glGetInteger(GL_TEXTURE_BINDING_2D),previousCopy=glGetInteger(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER);
        int previousPack=glGetInteger(GL_PACK_ALIGNMENT),previousRows=glGetInteger(GL_PACK_SKIP_ROWS),previousSwap=glGetInteger(GL_PACK_SWAP_BYTES);
        try(var stack=MemoryStack.stackPush()) {
            for(int formatId:new int[]{org.lwjgl.opengl.GL30C.GL_RGBA16F,org.lwjgl.opengl.GL30C.GL_RGB16F}) {
                var format=foundry.veil.port.NativeTextureFormats.fromGl(formatId);int components=formatId==org.lwjgl.opengl.GL30C.GL_RGBA16F?4:3;
                check(format.hasColorAspect() && !format.hasDepthAspect() && format.pixelSize()==components*2,"Native HDR formats must retain their real aspects and transfer width");
                try(var texture=device.createTexture("Native HDR storage",15,format,3,2,1,1);var view=device.createTextureView(texture);
                        var copied=device.createBuffer(()->"Native HDR packed readback",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_MAP_READ,(long)3*2*components*2)) {
                    GlStateManager._bindTexture(((GlTexture)texture).glId());
                    check(glGetTexLevelParameteri(GL_TEXTURE_2D,0,GL_TEXTURE_INTERNAL_FORMAT)==formatId,"Native texture creation must allocate the requested physical HDR storage");
                    try(var pass=device.createCommandEncoder().createRenderPass(()->"Native HDR draw",view,OptionalInt.of(0))) {pass.setPipeline(pipeline);pass.draw(0,3);}
                    var pixels=stack.mallocFloat(24);glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_FLOAT,pixels);
                    check(pixels.get(0)==4f && pixels.get(1)==2f && pixels.get(2)==0.5f,"Native framebuffer rendering must preserve values above one rather than clamp to RGBA8");
                    glPixelStorei(GL_PACK_ALIGNMENT,8);glPixelStorei(GL_PACK_SKIP_ROWS,1);glPixelStorei(GL_PACK_SWAP_BYTES,1);
                    device.createCommandEncoder().copyTextureToBuffer(texture,copied,0,()->{},0);
                    check(glGetInteger(GL_PACK_ALIGNMENT)==8 && glGetInteger(GL_PACK_SKIP_ROWS)==1 && glGetInteger(GL_PACK_SWAP_BYTES)==1,"Native readback must restore inherited pack layout and byte order");
                    glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,foundry.veil.port.NativeBufferHandles.id(copied));
                    var bytes=stack.malloc(3*2*components*2);org.lwjgl.opengl.GL15C.glGetBufferSubData(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,0,bytes);
                    check(bytes.getShort(0)==(short)0x4400 && bytes.getShort(2)==(short)0x4000 && bytes.getShort(4)==(short)0x3800,
                            "Native HDR copies must retain real half-float pixel values");
                    check(bytes.getShort(3*components*2)==(short)0x4400,"Odd-width RGB half-float readbacks must be tightly packed across rows");
                    glPixelStorei(GL_PACK_ALIGNMENT,previousPack);glPixelStorei(GL_PACK_SKIP_ROWS,previousRows);glPixelStorei(GL_PACK_SWAP_BYTES,previousSwap);
                }
            }
            var depthFormat=foundry.veil.port.NativeTextureFormats.fromGl(GL_DEPTH_COMPONENT16);
            try(var depth=device.createTexture("Native 16-bit depth",15,depthFormat,4,4,1,1)) {
                check(depthFormat.hasDepthAspect() && !depthFormat.hasColorAspect() && !depthFormat.hasStencilAspect(),"Extended depth formats must retain depth-only validation");
                device.createCommandEncoder().clearDepthTexture(depth,0.25);
                GlStateManager._bindTexture(((GlTexture)depth).glId());var values=stack.mallocFloat(16);glGetTexImage(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT,GL_FLOAT,values);
                check(java.lang.Math.abs(values.get(0)-0.25f)<0.00002f,"Native clears must work with actual extended depth storage");
            }
        } finally {
            GlStateManager._bindTexture(previousTexture);glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,previousCopy);
            glPixelStorei(GL_PACK_ALIGNMENT,previousPack);glPixelStorei(GL_PACK_SKIP_ROWS,previousRows);glPixelStorei(GL_PACK_SWAP_BYTES,previousSwap);
        }
    }
    private static void nativeBatchDefaults() {
        var device=RenderSystem.getDevice();var previousProjection=RenderSystem.getProjectionMatrixBuffer();var previousType=RenderSystem.getProjectionType();
        var previousTransform=foundry.veil.port.NativeUniformState.transformBinding();
        var target=new com.mojang.blaze3d.pipeline.RenderTarget("Native batch scalar defaults",false){};target.createBuffers(4,4);
        try(var projection=new net.minecraft.client.renderer.ProjectionMatrixBuffer("Batch scalar projection");var stack=MemoryStack.stackPush()) {
            var projectionSlice=projection.getBuffer(new org.joml.Matrix4f());
            var pipeline=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","batch_defaults"))
                    .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","batch_defaults"))
                    .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","batch_defaults"))
                    .withUniform("Projection",com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
                    .withUniform("DynamicTransforms",com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
                    .withVertexFormat(DefaultVertexFormat.POSITION,VertexFormat.Mode.TRIANGLES).withCull(false).build();
            String vertex="#version 150\nin vec3 Position;uniform mat4 ModelViewMat;uniform mat4 ProjMat;void main(){gl_Position=ProjMat*ModelViewMat*vec4(Position,1.0);}";
            String fragment="#version 150\nuniform vec4 ColorModulator;out vec4 Color;void main(){Color=ColorModulator;}";
            check(device.precompilePipeline(pipeline,(id,type)->type==ShaderType.VERTEX?vertex:fragment).isValid(),"The batch compatibility pipeline must compile");
            var data=stack.malloc(36);data.asFloatBuffer().put(new float[]{-1,-1,0,3,-1,0,-1,3,0});
            try(var vertices=device.createBuffer(()->"Batch scalar vertices",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,data)) {
                var red=RenderSystem.getDynamicUniforms().writeTransform(new org.joml.Matrix4f(),new org.joml.Vector4f(1,0,0,1),new org.joml.Vector3f(),new org.joml.Matrix4f());
                var blue=RenderSystem.getDynamicUniforms().writeTransform(new org.joml.Matrix4f(),new org.joml.Vector4f(0,0,1,1),new org.joml.Vector3f(),new org.joml.Matrix4f());
                var indices=RenderSystem.getSequentialBuffer(VertexFormat.Mode.TRIANGLES);var indexBuffer=indices.getBuffer(3);
                var first=new com.mojang.blaze3d.systems.RenderPass.Draw<Void>(0,vertices,null,null,0,3,0,(unused,uploader)->uploader.upload("DynamicTransforms",red));
                var second=new com.mojang.blaze3d.systems.RenderPass.Draw<Void>(0,vertices,null,null,0,3,0,(unused,uploader)->uploader.upload("DynamicTransforms",blue));
                try(var pass=device.createCommandEncoder().createRenderPass(()->"Two actual scalar batch draws",target.getColorTextureView(),OptionalInt.of(0))) {
                    pass.setPipeline(pipeline);pass.setUniform("Projection",projectionSlice);
                    pass.drawMultipleIndexed(java.util.List.of(first,second),indexBuffer,indices.type(),java.util.List.of("DynamicTransforms"),null);
                }
                color(target.getColorTexture(),0,0,255);
            }
        } finally {RenderSystem.setProjectionMatrix(previousProjection,previousType);foundry.veil.port.NativeUniformState.restoreTransform(previousTransform);target.destroyBuffers();}
    }
    private static float[] uniformFloats(com.mojang.blaze3d.buffers.GpuBufferSlice slice,int offset,int count) {
        int previous=glGetInteger(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER);
        try(var stack=MemoryStack.stackPush()) {
            glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,foundry.veil.port.NativeBufferHandles.id(slice.buffer()));
            var data=stack.mallocFloat(count);org.lwjgl.opengl.GL15C.glGetBufferSubData(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,slice.offset()+offset,data);
            float[] result=new float[count];data.get(result);return result;
        } finally {glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_READ_BUFFER,previous);}
    }
    private static void nativeUniformSnapshots() {
        var previousProjection=RenderSystem.getProjectionMatrixBuffer();var previousType=RenderSystem.getProjectionType();
        var previousLights=RenderSystem.getShaderLights();var previousFog=RenderSystem.getShaderFog();
        var previousGlobals=RenderSystem.getGlobalSettingsUniform();var previousDynamic=foundry.veil.port.NativeUniformState.boundDynamic();
        var projection=new net.minecraft.client.renderer.ProjectionMatrixBuffer("Native CPU snapshot fixture");
        var lighting=new com.mojang.blaze3d.platform.Lighting();
        var fog=new net.minecraft.client.renderer.fog.FogRenderer();
        var globals=new net.minecraft.client.renderer.GlobalSettingsUniform();
        var target=new com.mojang.blaze3d.pipeline.RenderTarget("Uniform binding fixture",false){};target.createBuffers(4,4);
        try {
            var matrix=new org.joml.Matrix4f().perspective(1.1f,1.5f,0.05f,500);
            var slice=projection.getBuffer(matrix);RenderSystem.setProjectionMatrix(slice,com.mojang.blaze3d.ProjectionType.PERSPECTIVE);
            check(foundry.veil.port.NativeUniformState.projection().equals(matrix),"Projection snapshots must follow the actual native upload");
            check(java.util.Arrays.equals(uniformFloats(slice,0,16),matrix.get(new float[16])),"Projection snapshots must match physical GPU uniform bytes");
            var returned=foundry.veil.port.NativeUniformState.projection();returned.zero();
            check(foundry.veil.port.NativeUniformState.projection().equals(matrix),"Projection readers must not mutate the captured owner");
            var model=new org.joml.Matrix4f().translation(2,3,4);var color=new org.joml.Vector4f(0.1f,0.2f,0.3f,0.4f);
            var offset=new org.joml.Vector3f(5,6,7);var texture=new org.joml.Matrix4f().scaling(2,3,1);
            var dynamic=RenderSystem.getDynamicUniforms().writeTransform(model,color,offset,texture);
            model.zero();color.zero();offset.zero();texture.zero();
            try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Snapshot single bind",target.getColorTextureView(),OptionalInt.empty())) {pass.setUniform("DynamicTransforms",dynamic);}
            var captured=foundry.veil.port.NativeUniformState.dynamic();
            check(captured.modelView().m30()==2 && captured.color().w()==0.4f && captured.offset().z()==7 && captured.textureMatrix().m11()==3,
                    "Dynamic snapshots must retain native upload values despite later input mutation");
            check(uniformFloats(dynamic,64,4)[3]==captured.color().w() && uniformFloats(dynamic,80,3)[2]==captured.offset().z(),"Dynamic snapshots must match physical GPU color/offset storage");
            var batch=RenderSystem.getDynamicUniforms().writeTransforms(
                    new net.minecraft.client.renderer.DynamicUniforms.Transform(new org.joml.Matrix4f().translation(8,0,0),new org.joml.Vector4f(1),new org.joml.Vector3f(),new org.joml.Matrix4f()),
                    new net.minecraft.client.renderer.DynamicUniforms.Transform(new org.joml.Matrix4f().translation(9,0,0),new org.joml.Vector4f(0.5f),new org.joml.Vector3f(),new org.joml.Matrix4f()));
            try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Snapshot batch bind",target.getColorTextureView(),OptionalInt.empty())) {
                pass.setUniform("DynamicTransforms",batch[0]);check(foundry.veil.port.NativeUniformState.dynamic().modelView().m30()==8,"Batch snapshots must select the bound slice, rather than the last upload");
                pass.setUniform("DynamicTransforms",batch[1]);check(foundry.veil.port.NativeUniformState.dynamic().modelView().m30()==9,"Switching native transform slices must switch CPU snapshots");
            }
            lighting.updateLevel(net.minecraft.world.level.CardinalLighting.Type.DEFAULT);lighting.setupFor(com.mojang.blaze3d.platform.Lighting.Entry.LEVEL);
            var lights=foundry.veil.port.NativeUniformState.lights();var lightBytes=uniformFloats(RenderSystem.getShaderLights(),0,8);
            check(lightBytes[0]==lights.first().x() && lightBytes[4]==lights.second().x(),"Lighting snapshots must match native std140 vector padding");
            lighting.setupFor(com.mojang.blaze3d.platform.Lighting.Entry.ENTITY_IN_UI);
            check(!foundry.veil.port.NativeUniformState.lights().first().equals(lights.first()),"Lighting snapshots must follow the native entry selection");
            globals.update(123,456,0.8,12000,net.minecraft.client.DeltaTracker.ONE,3,new net.minecraft.world.phys.Vec3(1.2,2.3,3.4),false);
            var globalState=foundry.veil.port.NativeUniformState.globals();var globalBytes=uniformFloats(RenderSystem.getGlobalSettingsUniform().slice(),32,4);
            check(globalState.width()==123 && globalState.height()==456 && globalState.gameTime()==globalBytes[3],"Global snapshots must retain screen size and the native game-time calculation");
            RenderSystem.setShaderFog(fog.getBuffer(net.minecraft.client.renderer.fog.FogRenderer.FogMode.NONE));
            var fogState=foundry.veil.port.NativeUniformState.fog();var fogBytes=uniformFloats(RenderSystem.getShaderFog(),0,8);
            check(fogState.environmentalStart()==Float.MAX_VALUE && fogState.environmentalStart()==fogBytes[4] && fogState.color().x()==fogBytes[0],"No-fog snapshots must describe the actual native empty buffer");
            // A native pipeline with compatibility scalars must consume its own bound buffers,
            // including an overridden projection and a backend-selected transform slice.
            try(var alternate=new net.minecraft.client.renderer.ProjectionMatrixBuffer("Per-draw projection override")) {
                var overriddenProjection=alternate.getBuffer(new org.joml.Matrix4f());
                var drawTransform=RenderSystem.getDynamicUniforms().writeTransform(new org.joml.Matrix4f(),new org.joml.Vector4f(0.25f,0.5f,0.75f,1),new org.joml.Vector3f(),new org.joml.Matrix4f());
                lighting.setupFor(com.mojang.blaze3d.platform.Lighting.Entry.LEVEL);
                var builder=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","native_defaults"))
                        .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","native_defaults"))
                        .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","native_defaults"))
                        .withVertexFormat(DefaultVertexFormat.EMPTY,VertexFormat.Mode.TRIANGLES).withCull(false);
                for(String name:new String[]{"Projection","DynamicTransforms","Lighting","Globals","Fog"})builder.withUniform(name,com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER);
                var pipeline=builder.build();
                String vertex="#version 150\nuniform mat4 ModelViewMat;uniform mat4 ProjMat;uniform mat4 TextureMat;uniform vec3 ChunkOffset;out float TextureValue;void main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=ProjMat*ModelViewMat*vec4(p*2.0-1.0+ChunkOffset.xy*0.001,0.0,1.0);TextureValue=TextureMat[0].x;}";
                String fragment="#version 150\nuniform vec4 ColorModulator;uniform vec2 ScreenSize;uniform float GameTime;uniform vec3 Light0_Direction;uniform float FogEnd;in float TextureValue;out vec4 Color;void main(){float valid=(ScreenSize.x>0.0 && GameTime>=0.0 && Light0_Direction.y>0.0 && FogEnd>0.0 && TextureValue>0.0)?1.0:0.0;Color=ColorModulator*valid;}";
                var compiled=RenderSystem.getDevice().precompilePipeline(pipeline,(id,type)->type==ShaderType.VERTEX?vertex:fragment);
                check(compiled.isValid(),"Native compatibility defaults must link against real scalar GLSL uniforms");
                var program=((com.mojang.blaze3d.opengl.GlRenderPipeline)compiled).program();
                check(((foundry.veil.ext.ScalarProgramExtension)program).veil$hasDefaultScalars(),"Native owners must identify active scalar defaults without treating UBO members as scalars");
                try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Actual native default scalar draw",target.getColorTextureView(),OptionalInt.of(0))) {
                    pass.setPipeline(pipeline);pass.setUniform("Projection",overriddenProjection);pass.setUniform("DynamicTransforms",drawTransform);
                    pass.setUniform("Lighting",RenderSystem.getShaderLights());pass.setUniform("Globals",RenderSystem.getGlobalSettingsUniform());pass.setUniform("Fog",RenderSystem.getShaderFog());
                    foundry.veil.port.NativeUniformState.bindDynamic(batch[0]);
                    pass.draw(0,3);
                }
                color(target.getColorTexture(),63,127,191);
                int projectionLocation=glGetUniformLocation(program.getProgramId(),"ProjMat");
                try(var memory=MemoryStack.stackPush()) {
                    var data=memory.mallocFloat(16);glGetUniformfv(program.getProgramId(),projectionLocation,data);
                    check(data.get(15)==1 && matrix.m33()==0,"Scalar defaults must use the pass's projection override rather than a stale global matrix");
                }
                check(glGetUniformf(program.getProgramId(),glGetUniformLocation(program.getProgramId(),"GameTime"))==globalState.gameTime(),"Scalar defaults must preserve the native global game-time value");
            }

        } finally {
            RenderSystem.setProjectionMatrix(previousProjection,previousType);RenderSystem.setShaderLights(previousLights);
            RenderSystem.setShaderFog(previousFog);RenderSystem.setGlobalSettingsUniform(previousGlobals);
            foundry.veil.port.NativeUniformState.bindDynamic(previousDynamic);
            target.destroyBuffers();projection.close();lighting.close();fog.close();globals.close();
        }
    }
    private static void scalarNativePrograms() {
        var device=RenderSystem.getDevice();
        var pipeline=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","scalar_extension"))
                .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","scalar_extension"))
                .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","scalar_extension"))
                .withVertexFormat(DefaultVertexFormat.EMPTY,VertexFormat.Mode.TRIANGLES).withCull(false).build();
        var compiled=device.precompilePipeline(pipeline,(id,type)->type==ShaderType.VERTEX?VERTEX:
                "#version 150\nuniform float Strength;out vec4 Color;void main(){Color=vec4(0.0,Strength,0.0,1.0);}");
        check(compiled.isValid(),"The scalar-extension pipeline must link with the native GL program owner");
        var program=((com.mojang.blaze3d.opengl.GlRenderPipeline)compiled).program();
        var extension=(foundry.veil.ext.ScalarProgramExtension)program;
        var strength=extension.veil$getScalarUniform("Strength");
        check(strength!=null && strength==extension.veil$getScalarUniform("Strength"),"Native scalar views must be cached by program identity");
        check(extension.veil$getScalarUniform("MissingScalar")==null && extension.veil$getScalarUniform("Globals")==null,
                "Missing scalars and uniform-buffer names must not masquerade as scalar locations");
        var target=new com.mojang.blaze3d.pipeline.RenderTarget("Native scalar fixture",false){};target.createBuffers(4,4);
        try {
            strength.set(1f);
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Native injected scalar draw",target.getColorTextureView(),OptionalInt.of(0))) {
                pass.setPipeline(pipeline);pass.draw(0,3);
            }
            green(target.getColorTexture());
            strength.set(0f);
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Native scalar update",target.getColorTextureView(),OptionalInt.of(0))) {
                pass.setPipeline(pipeline);pass.draw(0,3);
            }
            color(target.getColorTexture(),0,0,0);
            strength.close();check(glIsProgram(program.getProgramId()),"Scalar views must not assume ownership of a native program");
            device.clearPipelineCache();
            try{strength.set(1f);throw new AssertionError("Expected closed shader-owner rejection");}catch(IllegalStateException expected){checks++;}
            try{extension.veil$getScalarUniform("Strength");throw new AssertionError("Expected closed native-program rejection");}catch(IllegalStateException expected){checks++;}
        } finally {target.destroyBuffers();}
    }
    private static void nativeVaoPipelines() {
        var device=RenderSystem.getDevice();
        var pipeline=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","raw_vao"))
                .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","raw_vao"))
                .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","raw_vao"))
                .withVertexFormat(DefaultVertexFormat.POSITION,VertexFormat.Mode.TRIANGLES).withCull(false).build();
        String vertex="#version 150\nin vec3 Position;void main(){gl_Position=vec4(Position,1.0);}";
        check(device.precompilePipeline(pipeline,(id,type)->type==ShaderType.VERTEX?vertex:GREEN).isValid(),"Raw VAO native pipeline must compile");
        var target=new com.mojang.blaze3d.pipeline.RenderTarget("Raw VAO integration",false){};target.createBuffers(16,16);
        var output=new net.minecraft.client.renderer.rendertype.OutputTarget("raw_vao",()->target);
        var type=net.minecraft.client.renderer.rendertype.RenderType.create("raw_vao",net.minecraft.client.renderer.rendertype.RenderSetup.builder(pipeline).setOutputTarget(output).createRenderSetup());
        int oldVao=glGetInteger(org.lwjgl.opengl.GL30C.GL_VERTEX_ARRAY_BINDING),oldArray=glGetInteger(org.lwjgl.opengl.GL15C.GL_ARRAY_BUFFER_BINDING);
        int vao=org.lwjgl.opengl.GL30C.glGenVertexArrays(),vbo=org.lwjgl.opengl.GL15C.glGenBuffers();
        int read=glGetInteger(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER_BINDING),program=glGetInteger(GL_CURRENT_PROGRAM);
        boolean oldBlend=glIsEnabled(GL_BLEND);int previousMask=glGetInteger(GL_STENCIL_WRITEMASK);
        var matrices=new org.joml.Matrix4f(RenderSystem.getModelViewStack());
        try(var stack=MemoryStack.stackPush()) {
            org.lwjgl.opengl.GL30C.glBindVertexArray(vao);glBindBuffer(org.lwjgl.opengl.GL15C.GL_ARRAY_BUFFER,vbo);
            org.lwjgl.opengl.GL15C.glBufferData(org.lwjgl.opengl.GL15C.GL_ARRAY_BUFFER,stack.floats(-1,-1,0,3,-1,0,-1,3,0),org.lwjgl.opengl.GL15C.GL_STATIC_DRAW);
            glVertexAttribPointer(0,3,GL_FLOAT,false,12,0L);glEnableVertexAttribArray(0);
            GlStateManager._enableBlend();GlStateManager._stencilMask(0x3f);glStencilMaskSeparate(GL_BACK,0x07);
            try(var scope=foundry.veil.port.NativeRenderTypeScope.open(type)) {
                check(!glIsEnabled(GL_BLEND),"Preparing a native opaque pipeline must apply its actual blend state");
                glDrawArrays(GL_TRIANGLES,0,3);
            }
            check(glIsEnabled(GL_BLEND),"Closing a native VAO pipeline must restore the caller's blend state");
            check(glGetInteger(GL_STENCIL_WRITEMASK)==0x3f && glGetInteger(GL_STENCIL_BACK_WRITEMASK)==0x07,"Native VAO cleanup must preserve separate external stencil masks");
            GlStateManager._stencilMask(0x3f);
            check(glGetInteger(GL_STENCIL_BACK_WRITEMASK)==0x3f,"The next cached native stencil write must refresh both faces");
            check(glGetInteger(org.lwjgl.opengl.GL30C.GL_READ_FRAMEBUFFER_BINDING)==read && glGetInteger(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER_BINDING)==draw,"Native VAO cleanup must restore caller framebuffer bindings");
            check(glGetInteger(GL_CURRENT_PROGRAM)==program && glGetInteger(org.lwjgl.opengl.GL30C.GL_VERTEX_ARRAY_BINDING)==vao,"Native VAO cleanup must restore caller program and vertex array");
            green(target.getColorTexture());
            var broken=net.minecraft.client.renderer.rendertype.RenderType.create("raw_failure",net.minecraft.client.renderer.rendertype.RenderSetup.builder(pipeline).setOutputTarget(output)
                    .setLayeringTransform(new net.minecraft.client.renderer.rendertype.LayeringTransform("raw_failure",m->{m.translate(1,2,3);throw new IllegalStateException("raw scope fixture failure");})).createRenderSetup());
            try{foundry.veil.port.NativeRenderTypeScope.open(broken);throw new AssertionError("Expected failing native scope");}catch(IllegalStateException expected){check(expected.getMessage().equals("raw scope fixture failure"),"Layering failures must retain their original error");}
            check(RenderSystem.getModelViewStack().equals(matrices),"A failing native scope must restore the caller's matrix stack");
            check(glGetInteger(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER_BINDING)==draw && glGetInteger(GL_CURRENT_PROGRAM)==program,"Failed native scope construction must not corrupt its caller");
            try(var scope=foundry.veil.port.NativeRenderTypeScope.open(type)) {glDrawArrays(GL_TRIANGLES,0,3);}
            green(target.getColorTexture());
        } finally {
            GlStateManager._stencilMask(previousMask);if(oldBlend)GlStateManager._enableBlend();else GlStateManager._disableBlend();
            org.lwjgl.opengl.GL30C.glBindVertexArray(oldVao);glBindBuffer(org.lwjgl.opengl.GL15C.GL_ARRAY_BUFFER,oldArray);
            org.lwjgl.opengl.GL15C.glDeleteBuffers(vbo);org.lwjgl.opengl.GL30C.glDeleteVertexArrays(vao);target.destroyBuffers();
        }
    }
    private static void extendedTextures() {
        var client=Minecraft.getInstance();var manager=client.getTextureManager();
        var cubeId=net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_gpu_checks","textures/checks/cube.png");
        var cube=manager.getTexture(cubeId);
        check(cube instanceof foundry.veil.api.client.render.texture.SimpleCubemapTexture,"Texture metadata must select an actual cubemap resource");
        var cubeSource=(foundry.veil.ext.AbstractTextureExtension)cube;
        int cubeTexture=cubeSource.getTextureId();
        check(cubeSource.getTextureTarget()==org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP && glIsTexture(cubeTexture),"Cubemap lookup must expose its owned live GL target");
        int binding=glGetInteger(org.lwjgl.opengl.GL13C.GL_TEXTURE_BINDING_CUBE_MAP);
        try(var stack=MemoryStack.stackPush()) {
            glBindTexture(org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP,cubeTexture);
            int[][] expected={{255,0,0},{0,0,255},{255,255,0},{0,255,255},{0,255,0},{255,0,255}};
            net.minecraft.core.Direction[] faces={net.minecraft.core.Direction.WEST,net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.UP,
                    net.minecraft.core.Direction.DOWN,net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.NORTH};
            var pixels=stack.malloc(16);
            for(int i=0;i<faces.length;i++) {
                int face=foundry.veil.api.client.render.texture.CubemapTexture.getGlFace(faces[i]);
                check(glGetTexLevelParameteri(face,0,GL_TEXTURE_WIDTH)==2,"Every cube face must retain its decoded tile size");
                glGetTexImage(face,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
                check(Byte.toUnsignedInt(pixels.get(0))==expected[i][0] && Byte.toUnsignedInt(pixels.get(1))==expected[i][1] && Byte.toUnsignedInt(pixels.get(2))==expected[i][2],"Cubemap faces must preserve cross-layout orientation and image contents");
            }
            check(glGetTexParameteri(org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP,GL_TEXTURE_WRAP_S)==org.lwjgl.opengl.GL12C.GL_CLAMP_TO_EDGE,
                    "Texture clamp metadata must control addressing rather than enable nonexistent mipmaps");
            check(glGetTexParameteri(org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP,GL_TEXTURE_MIN_FILTER)==GL_NEAREST,"A level-zero cube must remain complete when clamp metadata is enabled");
        } finally {glBindTexture(org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP,binding);}
        var layer0=net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_gpu_checks","textures/checks/layer0.png");
        var layer1=net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_gpu_checks","textures/checks/layer1.png");
        var arrayId=net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_gpu_checks","runtime_layer_array");
        var array=new foundry.veil.api.client.render.texture.SimpleArrayTexture(layer0,layer1);
        var pending=((foundry.veil.ext.TextureManagerExtension)manager).veil$registerPreloadedTexture(arrayId,array,Runnable::run);
        check(pending.isDone(),"A render-thread preloaded registration must finish applying without queuing back onto itself");pending.join();
        check(manager.getTexture(arrayId)==array,"Preloaded array registration must publish the loaded resource");
        int arrayTexture=array.getId();
        int previous=glGetInteger(org.lwjgl.opengl.GL30C.GL_TEXTURE_BINDING_2D_ARRAY);
        try(var stack=MemoryStack.stackPush()) {
            glBindTexture(org.lwjgl.opengl.GL30C.GL_TEXTURE_2D_ARRAY,arrayTexture);
            check(glGetTexLevelParameteri(org.lwjgl.opengl.GL30C.GL_TEXTURE_2D_ARRAY,0,org.lwjgl.opengl.GL12C.GL_TEXTURE_DEPTH)==2,"Array resources must preserve both layers");
            var pixels=stack.malloc(32);glGetTexImage(org.lwjgl.opengl.GL30C.GL_TEXTURE_2D_ARRAY,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            check(Byte.toUnsignedInt(pixels.get(0))==255 && Byte.toUnsignedInt(pixels.get(16+2))==255,"Array image uploads must preserve independent layer colors");
        } finally {glBindTexture(org.lwjgl.opengl.GL30C.GL_TEXTURE_2D_ARRAY,previous);}
        var invalid=net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_gpu_checks","textures/checks/bad_cube.png");
        try{manager.getTexture(invalid);throw new AssertionError("Expected invalid cube layout rejection");}catch(java.io.UncheckedIOException expected){checks++;}
        foundry.veil.port.ReloadListeners.reload(manager,client.getResourceManager(),Runnable::run,Runnable::run).join();
        check(manager.getTexture(cubeId)==cube && manager.getTexture(arrayId)==array,"Native resource reloading must retain extended texture registrations");
        check(glIsTexture(((foundry.veil.ext.AbstractTextureExtension)cube).getTextureId()) && glIsTexture(array.getId()),"Extended resources must upload live textures after the shared reload barrier");
        manager.release(cubeId);manager.release(arrayId);
        check(!glIsTexture(cubeTexture) && !glIsTexture(arrayTexture),"Releasing extended registrations must delete their owned GL objects");
    }
    private static void clearTargets() {
        var target = new com.mojang.blaze3d.pipeline.RenderTarget("Native selective clear fixture",true){};
        var other = new com.mojang.blaze3d.pipeline.RenderTarget("Independent clear policy",false){};
        try {
            target.createBuffers(4,4);other.createBuffers(4,4);
            var device=RenderSystem.getDevice();
            device.createCommandEncoder().clearDepthTexture(target.getDepthTexture(),0.25);
            foundry.veil.port.NativeRenderTargets.setClearColor(target,0.25f,0.5f,0.75f,1);
            ((foundry.veil.ext.PerformanceRenderTargetExtension)target).veil$clearColorBuffer(false);
            color(target.getColorTexture(),63,127,191);
            check(foundry.veil.port.NativeRenderTargets.clearColor(other).equals(new foundry.veil.port.NativeRenderTargets.ClearColor(1,1,1,0)),"Clear policies must remain independent per render target");
            int previous=glGetInteger(GL_TEXTURE_BINDING_2D);
            try(var stack=MemoryStack.stackPush()) {
                GlStateManager._bindTexture(foundry.veil.port.NativeRenderTargets.depthTexture(target));
                var depth=stack.mallocFloat(16);glGetTexImage(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT,GL_FLOAT,depth);
                check(Math.abs(depth.get(0)-0.25)<1e-6,"Color-only clearing must preserve depth storage");
            } finally {GlStateManager._bindTexture(previous);}
            foundry.veil.port.NativeRenderTargets.setClearColor(target,2,-1,1,1);
            ((foundry.veil.ext.PerformanceRenderTargetExtension)target).veil$clearColorBuffer(false);
            color(target.getColorTexture(),255,0,255);
            var previousColor=foundry.veil.port.NativeRenderTargets.clearColor(target);
            try{foundry.veil.port.NativeRenderTargets.setClearColor(target,Float.NaN,0,0,1);throw new AssertionError("Expected non-finite clear rejection");}catch(IllegalArgumentException expected){checks++;}
            check(foundry.veil.port.NativeRenderTargets.clearColor(target).equals(previousColor),"Rejected clear policy changes must retain the prior color");
            target.destroyBuffers();
            try{((foundry.veil.ext.PerformanceRenderTargetExtension)target).veil$clearColorBuffer(false);throw new AssertionError("Expected disposed target rejection");}catch(IllegalStateException expected){checks++;}
        } finally {target.destroyBuffers();other.destroyBuffers();}
    }
    private static com.mojang.blaze3d.vertex.MeshData triangle(com.mojang.blaze3d.vertex.ByteBufferBuilder arena) {
        var builder=new com.mojang.blaze3d.vertex.BufferBuilder(arena,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION);
        builder.addVertex(-1,-1,0);builder.addVertex(3,-1,0);builder.addVertex(-1,3,0);return builder.buildOrThrow();
    }
    private static void layeredMeshes() {
        var device=RenderSystem.getDevice();
        var red=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","layer_red"))
                .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","layer_position"))
                .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","layer_red"))
                .withVertexFormat(DefaultVertexFormat.POSITION,VertexFormat.Mode.TRIANGLES).withCull(false).build();
        var green=red.toBuilder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","layer_green"))
                .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","layer_green"))
                .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(java.util.Optional.of(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT),15)).build();
        String vertex="#version 150\nin vec3 Position;void main(){gl_Position=vec4(Position,1.0);}";
        check(device.precompilePipeline(red,(id,type)->type==ShaderType.VERTEX?vertex:GREEN.replace("0.0,1.0,0.0,1.0","1.0,0.0,0.0,1.0")).isValid(),"First native mesh layer must compile");
        check(device.precompilePipeline(green,(id,type)->type==ShaderType.VERTEX?vertex:GREEN.replace("0.0,1.0,0.0,1.0","0.0,1.0,0.0,0.5")).isValid(),"Second native mesh layer must compile");
        var target=new com.mojang.blaze3d.pipeline.RenderTarget("Layered mesh fixture",false){};target.createBuffers(16,16);
        var output=new net.minecraft.client.renderer.rendertype.OutputTarget("layered_fixture",()->target);
        var first=net.minecraft.client.renderer.rendertype.RenderType.create("red",net.minecraft.client.renderer.rendertype.RenderSetup.builder(red).setOutputTarget(output).createRenderSetup());
        var second=net.minecraft.client.renderer.rendertype.RenderType.create("green",net.minecraft.client.renderer.rendertype.RenderSetup.builder(green).setOutputTarget(output).createRenderSetup());
        var before=new org.joml.Matrix4f(RenderSystem.getModelViewStack());
        try(var arena=new com.mojang.blaze3d.vertex.ByteBufferBuilder(128)) {
            var layered=new foundry.veil.port.NativeLayeredRenderType(first,new net.minecraft.client.renderer.rendertype.RenderType[]{second},"fixture",2048,true);
            var mesh=triangle(arena);layered.draw(mesh);color(target.getColorTexture(),128,128,0);
            check(layered.bufferSize()==2048 && layered.sortOnUpload(),"Layered native render types must retain aggregate buffer/sort metadata");
            try{mesh.vertexBuffer();throw new AssertionError("Expected released mesh storage");}catch(IllegalStateException expected){checks++;}
            var broken=net.minecraft.client.renderer.rendertype.RenderType.create("failing_layer",net.minecraft.client.renderer.rendertype.RenderSetup.builder(green).setOutputTarget(output)
                    .setLayeringTransform(new net.minecraft.client.renderer.rendertype.LayeringTransform("fixture_failure",matrices->{matrices.translate(1,2,3);throw new IllegalStateException("layering failure");})).createRenderSetup());
            var failed=triangle(arena);
            try{foundry.veil.port.NativeLayeredMesh.draw(failed,java.util.List.of(first,broken));throw new AssertionError("Expected failing layer");}catch(IllegalStateException expected){check(expected.getMessage().equals("layering failure"),"Layer failures must retain the original error");}
            check(RenderSystem.getModelViewStack().equals(before),"Failing layers must restore the caller's model-view stack");
            try{failed.vertexBuffer();throw new AssertionError("Expected released failed mesh storage");}catch(IllegalStateException expected){checks++;}
        } finally {target.destroyBuffers();}
    }
    private static void run() {
        var device=RenderSystem.getDevice();
        var pipeline=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check", "program_binding"))
                .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check", "program_binding")).withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check", "program_binding"))
                .withVertexFormat(DefaultVertexFormat.EMPTY,VertexFormat.Mode.TRIANGLES).withCull(false).build();
        check(device.precompilePipeline(pipeline,(id,type)->type==ShaderType.VERTEX?VERTEX:GREEN).isValid(),"Native render pipeline must compile actual test shaders");
        var texture=device.createTexture("Native program checks",GpuTexture.USAGE_RENDER_ATTACHMENT|GpuTexture.USAGE_COPY_SRC|GpuTexture.USAGE_TEXTURE_BINDING,TextureFormat.RGBA8,16,16,1,1);
        var view=device.createTextureView(texture);int external=externalProgram();
        try {
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Initial native draw",view,OptionalInt.of(0))) {pass.setPipeline(pipeline);pass.draw(0,3);}
            int nativeProgram=glGetInteger(GL_CURRENT_PROGRAM);check(nativeProgram!=0,"Native draw must bind its linked program");green(texture);
            ExternalProgramBinding.use(external);check(glGetInteger(GL_CURRENT_PROGRAM)==external,"Veil must bind its actual external GL program");
            foundry.veil.port.ExternalProgramSelection.set(()->()->external);
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Native draw after external bind",view,OptionalInt.of(0))) {pass.setPipeline(pipeline);pass.draw(0,3);}
            check(glGetInteger(GL_CURRENT_PROGRAM)==nativeProgram,"Native encoder must rebind its cached program after external binding");
            check(foundry.veil.port.ExternalProgramSelection.get()==null,"A native draw must clear a stale external shader selection");green(texture);
            ExternalProgramBinding.use(external);ExternalProgramBinding.use(0);check(glGetInteger(GL_CURRENT_PROGRAM)==0,"Veil unbinding must clear the current program");
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Native draw after external unbind",view,OptionalInt.of(0))) {pass.setPipeline(pipeline);pass.draw(0,3);}
            check(glGetInteger(GL_CURRENT_PROGRAM)==nativeProgram,"Native encoder must rebind its program after Veil unbinds");green(texture);
            indexBuffers();
            framebuffers();
            clearTargets();
            extendedTextures();
            nativeVaoPipelines();
            scalarNativePrograms();
            nativeUniformSnapshots();
            nativeBatchDefaults();
            extendedNativeFormats();
            checks+=FramebufferReferenceChecks.run();
            layeredMeshes();
            checks+=NativeProgramRegistryChecks.run();
            check(glGetError()==GL_NO_ERROR,"Program and index interoperability checks must not leave GL errors");
            System.out.println(checks+" actual native GPU program integration checks passed");
        } finally {ExternalProgramBinding.use(0);glDeleteProgram(external);view.close();texture.close();}
    }
}
