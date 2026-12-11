package portchecks.gpu;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.port.*;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL30C.*;

/** Owns real GL source framebuffers and exercises their native reference views. */
public final class FramebufferReferenceChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    private static final String VERTEX="#version 330\nvoid main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=vec4(p*2.0-1.0,0.0,1.0);}";
    private static RenderPipeline pipeline(String name,String fragment){
        var pipeline=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check",name))
                .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check",name))
                .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check",name))
                .withVertexFormat(DefaultVertexFormat.EMPTY,VertexFormat.Mode.TRIANGLES).withCull(false).build();
        check(RenderSystem.getDevice().precompilePipeline(pipeline,(id,type)->type==ShaderType.VERTEX?VERTEX:fragment).isValid(),"Reference framebuffer shaders must compile");return pipeline;
    }
    private static float[] pixels(int target,int id,int count){
        int binding=target==GL_TEXTURE_2D?GL_TEXTURE_BINDING_2D:GL_TEXTURE_BINDING_2D_ARRAY,previous=glGetInteger(binding);
        try(var stack=MemoryStack.stackPush();var pack=PixelPackScope.open()){
            org.lwjgl.opengl.GL15C.glBindBuffer(org.lwjgl.opengl.GL21C.GL_PIXEL_PACK_BUFFER,0);
            if(target==GL_TEXTURE_2D)GlStateManager._bindTexture(id);else glBindTexture(target,id);
            var data=stack.mallocFloat(count);glGetTexImage(target,0,GL_RGBA,GL_FLOAT,data);float[] result=new float[count];data.get(result);return result;
        }finally{if(target==GL_TEXTURE_2D)GlStateManager._bindTexture(previous);else glBindTexture(target,previous);}
    }
    private static final class Surface implements FramebufferSource {
        final int fbo,width,height;
        List<Attachment> colors;
        final Attachment depth;
        boolean alive=true;
        Surface(int fbo,int width,int height,List<Attachment> colors,Attachment depth){this.fbo=fbo;this.width=width;this.height=height;this.colors=colors;this.depth=depth;}
        public boolean alive(){return alive;}
        public int framebuffer(){return fbo;}
        public int width(){return width;}
        public int height(){return height;}
        public List<Attachment> colors(){return colors;}
        public Attachment depth(){return depth;}
    }
    private static final class FloatDepthTarget extends com.mojang.blaze3d.pipeline.RenderTarget {
        FloatDepthTarget(){super("Native floating-depth copy fixture",true);width=4;height=4;
            colorTexture=RenderSystem.getDevice().createTexture("Floating depth fixture color",15,NativeTextureFormats.fromGl(GL_RGBA16F),4,4,1,1);
            colorTextureView=RenderSystem.getDevice().createTextureView(colorTexture);
            depthTexture=RenderSystem.getDevice().createTexture("Floating depth fixture depth",15,NativeTextureFormats.fromGl(GL_DEPTH_COMPONENT32F),4,4,1,1);
            depthTextureView=RenderSystem.getDevice().createTextureView(depthTexture);
        }
    }
    private static void mrtAndRenderbuffer(){
        var device=RenderSystem.getDevice();var format=NativeTextureFormats.fromGl(GL_RGBA16F);
        int previousRead=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),previousDraw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),previousRbo=glGetInteger(GL_RENDERBUFFER_BINDING);
        int fbo=glGenFramebuffers(),rbo=glGenRenderbuffers();
        var first=device.createTexture("Owned reference color 0",15,format,4,4,1,1);var second=device.createTexture("Owned reference color 1",15,format,4,4,1,1);
        Surface surface=null;
        try{
            GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER,fbo);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,((GlTexture)first).glId(),0);
            glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT1,GL_TEXTURE_2D,((GlTexture)second).glId(),0);
            glBindRenderbuffer(GL_RENDERBUFFER,rbo);glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH_COMPONENT32F,4,4);glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,rbo);
            glDrawBuffers(new int[]{GL_COLOR_ATTACHMENT0,GL_COLOR_ATTACHMENT1});check(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"Source MRT framebuffer must be complete");
            surface=new Surface(fbo,4,4,List.of(new FramebufferSource.Attachment(((GlTexture)first).glId(),true,GL_TEXTURE_2D,-1,GL_RGBA16F,1),new FramebufferSource.Attachment(((GlTexture)second).glId(),true,GL_TEXTURE_2D,-1,GL_RGBA16F,1)),new FramebufferSource.Attachment(rbo,false,0,-1,GL_DEPTH_COMPONENT32F,1));
            var pipeline=pipeline("reference_mrt","#version 330\nlayout(location=0)out vec4 A;layout(location=1)out vec4 B;void main(){A=vec4(4.0,2.0,0.5,1.0);B=vec4(0.25,0.5,0.75,1.0);}");
            GpuTexture borrowed;
            try(var reference=new ReferenceRenderTarget("Borrowed MRT source",surface)){
                borrowed=reference.getColorTexture();check(((GlTexture)borrowed).glId()==((GlTexture)first).glId(),"Texture attachments must remain live zero-copy aliases");
                check(NativeRenderTargets.framebuffer(reference)==fbo,"Reference targets must preserve their owner's MRT framebuffer identity");
                try(var pass=device.createCommandEncoder().createRenderPass(()->"Actual MRT reference draw",reference.getColorTextureView(),OptionalInt.of(0),reference.getDepthTextureView(),OptionalDouble.of(0.25))){pass.setPipeline(pipeline);pass.draw(0,3);}
                var primary=pixels(GL_TEXTURE_2D,((GlTexture)first).glId(),64);var auxiliary=pixels(GL_TEXTURE_2D,((GlTexture)second).glId(),64);
                check(primary[0]==4f && primary[1]==2f,"Native draws through reference views must retain HDR in the original color texture");
                check(auxiliary[0]==0.25f && auxiliary[2]==0.75f,"Native draws through reference views must preserve all original MRT outputs");
                var depth=reference.getDepthTexture();
                try(var stack=MemoryStack.stackPush()){
                    int old=glGetInteger(GL_TEXTURE_BINDING_2D);GlStateManager._bindTexture(((GlTexture)depth).glId());var values=stack.mallocFloat(16);glGetTexImage(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT,GL_FLOAT,values);GlStateManager._bindTexture(old);
                    check(values.get(0)==0.25f,"Renderbuffer depth references must resolve the actual native pass clear");
                }
                device.createCommandEncoder().clearDepthTexture(depth,0.5);
                try(var stack=MemoryStack.stackPush();var pack=PixelPackScope.open()){
                    org.lwjgl.opengl.GL15C.glBindBuffer(org.lwjgl.opengl.GL21C.GL_PIXEL_PACK_BUFFER,0);GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,fbo);
                    var value=stack.mallocFloat(1);glReadPixels(0,0,1,1,GL_DEPTH_COMPONENT,GL_FLOAT,value);
                    check(value.get(0)==0.5f,"Native writes to a resolved depth reference must reach its owning renderbuffer");
                }
                var nativeTarget=new com.mojang.blaze3d.pipeline.RenderTarget("Independent native storage",false){};
                nativeTarget.createBuffers(7,5);var nativeStorage=nativeTarget.getColorTexture();
                try {
                    var override=(FramebufferTargetOverride)nativeTarget;override.veil$targetOverride(reference);
                    check(nativeTarget.width==4 && nativeTarget.height==4 && nativeTarget.useDepth && nativeTarget.getColorTexture()==reference.getColorTexture(),
                            "Native target overrides must delegate dimensions, depth flags and actual attachment views");
                    check(NativeRenderTargets.framebuffer(nativeTarget)==fbo,"Overridden native targets must expose the external MRT framebuffer");
                    try{override.veil$targetOverride(nativeTarget);throw new AssertionError("Expected override cycle rejection");}catch(IllegalArgumentException expected){checks++;}
                    check(override.veil$targetOverride()==reference,"Rejected overrides must preserve the existing attachment owner");
                    try{((FramebufferTargetOverride)reference).veil$targetOverride(nativeTarget);throw new AssertionError("Expected cross-target override cycle rejection");}catch(IllegalArgumentException expected){checks++;}
                    try(var facade=new ReferenceRenderTarget("Nested reference facade",surface)){
                        ((FramebufferTargetOverride)facade).veil$targetOverride(reference);
                        check(facade.getColorTexture()==reference.getColorTexture(),"Reference facades must delegate temporary attachment overrides without losing their own owner");
                    }
                    check(!reference.getColorTexture().isClosed(),"Closing an overriding facade must not close its delegated source target");

                    var copied=new FloatDepthTarget();
                    try {
                        copied.copyDepthFrom(nativeTarget);
                        int old=glGetInteger(GL_TEXTURE_BINDING_2D);GlStateManager._bindTexture(((GlTexture)copied.getDepthTexture()).glId());
                        try(var memory=MemoryStack.stackPush()){var values=memory.mallocFloat(16);glGetTexImage(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT,GL_FLOAT,values);
                            check(values.get(0)==0.5f,"Native depth copies must read delegated attachments instead of obsolete original storage fields");
                        }finally{GlStateManager._bindTexture(old);}
                    } finally {copied.destroyBuffers();}
                    nativeTarget.resize(8,6);
                    check(override.veil$targetOverride()==null && nativeTarget.width==8 && nativeTarget.height==6 && !nativeTarget.useDepth,
                            "Resizing native storage must detach temporary overrides and restore original layout flags");
                    check(nativeStorage.isClosed() && !reference.getColorTexture().isClosed(),"Native resizing must free only its original storage, retaining external framebuffer owners");
                } finally {nativeTarget.destroyBuffers();}
                // An explicit depth-less pass needs an MRT sibling rather than dropping color 1.
                try(var pass=device.createCommandEncoder().createRenderPass(()->"MRT reference without depth",reference.getColorTextureView(),OptionalInt.empty())){pass.setPipeline(pipeline);pass.draw(0,3);}
                check(pixels(GL_TEXTURE_2D,((GlTexture)second).glId(),64)[0]==0.25f,"Depth-less reference passes must retain auxiliary color attachments");
            }
            check(borrowed.isClosed() && glIsTexture(((GlTexture)first).glId()) && glIsTexture(((GlTexture)second).glId()) && glIsRenderbuffer(rbo),"Closing borrowed metadata must retain every source attachment owner");
            check(glIsFramebuffer(fbo),"Closing a native reference must not destroy the source framebuffer");
        }finally{
            if(surface!=null)surface.alive=false;
            GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,previousRead);GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,previousDraw);glBindRenderbuffer(GL_RENDERBUFFER,previousRbo);
            glDeleteFramebuffers(fbo);glDeleteRenderbuffers(rbo);first.close();second.close();
        }
    }
    private static void arrayLayer(){
        var device=RenderSystem.getDevice();int previousTexture=glGetInteger(GL_TEXTURE_BINDING_2D_ARRAY),read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        var owner=new GlTextureHandle(GL_TEXTURE_2D_ARRAY);int fbo=glGenFramebuffers();Surface surface=null;
        try(var stack=MemoryStack.stackPush()){
            owner.bind();var zeros=stack.callocFloat(128);
            try(var unpack=PixelUnpackScope.open()){glTexImage3D(GL_TEXTURE_2D_ARRAY,0,GL_RGBA16F,4,4,2,0,GL_RGBA,GL_FLOAT,zeros);}
            GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER,fbo);glFramebufferTextureLayer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,owner.id(),0,1);glDrawBuffer(GL_COLOR_ATTACHMENT0);
            check(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"Array-layer source framebuffer must be complete");
            surface=new Surface(fbo,4,4,List.of(new FramebufferSource.Attachment(owner.id(),true,GL_TEXTURE_2D_ARRAY,1,GL_RGBA16F,1)),null);
            var pipeline=pipeline("reference_array_layer","#version 330\nout vec4 Color;void main(){Color=vec4(4.0,2.0,0.5,1.0);}");
            try(var reference=new ReferenceRenderTarget("Native array-layer reference",surface)){
                var captured=reference.getColorTextureView();var texture=reference.getColorTexture();
                try(var pass=device.createCommandEncoder().createRenderPass(()->"Native array layer output",captured,OptionalInt.of(0))){pass.setPipeline(pipeline);pass.draw(0,3);}
                var data=pixels(GL_TEXTURE_2D_ARRAY,owner.id(),128);
                check(data[0]==0f && data[64]==4f,"Native reference output must write only its selected array layer");
                device.createCommandEncoder().clearColorTexture(texture,0xff00ff00);
                data=pixels(GL_TEXTURE_2D_ARRAY,owner.id(),128);check(data[0]==0f && data[65]==1f,"Native proxy clears must write back only to the referenced layer");
                owner.bind();var blue=stack.mallocFloat(64);for(int i=0;i<16;i++)blue.put(0).put(0).put(3).put(1);blue.flip();
                try(var unpack=PixelUnpackScope.open()){glTexSubImage3D(GL_TEXTURE_2D_ARRAY,0,0,0,1,4,4,1,GL_RGBA,GL_FLOAT,blue);}
                // A retained view must refresh before native sampling even after out-of-band owner writes.
                var sample=RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","reference_sample"))
                        .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","reference_sample"))
                        .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check","reference_sample"))
                        .withSampler("Source").withVertexFormat(DefaultVertexFormat.EMPTY,VertexFormat.Mode.TRIANGLES).withCull(false).build();
                check(device.precompilePipeline(sample,(id,type)->type==ShaderType.VERTEX?VERTEX:"#version 330\nuniform sampler2D Source;out vec4 Color;void main(){Color=texture(Source,vec2(0.5));}").isValid(),"Native reference sampler pipeline must compile");
                try(var output=device.createTexture("Reference sample HDR output",15,NativeTextureFormats.fromGl(GL_RGBA16F),4,4,1,1);var outputView=device.createTextureView(output)){
                    try(var pass=device.createCommandEncoder().createRenderPass(()->"Sample a retained reference",outputView,OptionalInt.of(0))){pass.setPipeline(sample);pass.bindTexture("Source",captured,RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.NEAREST));pass.draw(0,3);}
                    check(pixels(GL_TEXTURE_2D,((GlTexture)output).glId(),64)[2]==3f,"Retained native sampler views must observe live owner writes without HDR clipping");
                }
                var bytes=stack.malloc(4);bytes.put(new byte[]{(byte)255,0,0,(byte)255}).flip();
                device.createCommandEncoder().writeToTexture(texture,bytes,com.mojang.blaze3d.platform.NativeImage.Format.RGBA,0,0,0,0,1,1);
                data=pixels(GL_TEXTURE_2D_ARRAY,owner.id(),128);
                check(data[64]==1f && data[64+6]==3f && data[0]==0f,"Partial native proxy writes must preserve neighboring pixels and other layers");
                surface.colors=List.of(new FramebufferSource.Attachment(owner.id(),true,GL_TEXTURE_2D_ARRAY,0,GL_RGBA16F,1));
                GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER,fbo);glFramebufferTextureLayer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,owner.id(),0,0);
                var replacement=reference.getColorTextureView();check(captured.isClosed() && replacement!=captured,"Changing a mutable framebuffer attachment must invalidate prior native views");
                surface.alive=false;check(replacement.isClosed(),"Native views must become stale when their external framebuffer owner closes");
            }
            check(glIsTexture(owner.id()),"Array reference metadata must not take ownership of its original texture");
        }finally{
            if(surface!=null)surface.alive=false;
            GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,read);GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);glBindTexture(GL_TEXTURE_2D_ARRAY,previousTexture);glDeleteFramebuffers(fbo);owner.free();
        }
    }
    private static void multisampleAndStencil(){
        if(glGetInteger(GL_MAX_SAMPLES)<4)return;
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),rboBinding=glGetInteger(GL_RENDERBUFFER_BINDING);
        int fbo=glGenFramebuffers(),color=glGenRenderbuffers(),depth=glGenRenderbuffers();Surface surface=null;
        try {
            glBindRenderbuffer(GL_RENDERBUFFER,color);glRenderbufferStorageMultisample(GL_RENDERBUFFER,4,GL_RGBA16F,4,4);
            glBindRenderbuffer(GL_RENDERBUFFER,depth);glRenderbufferStorageMultisample(GL_RENDERBUFFER,4,GL_DEPTH24_STENCIL8,4,4);
            GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER,fbo);glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,color);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_STENCIL_ATTACHMENT,GL_RENDERBUFFER,depth);glDrawBuffer(GL_COLOR_ATTACHMENT0);
            check(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"Multisample reference source must be complete");
            surface=new Surface(fbo,4,4,List.of(new FramebufferSource.Attachment(color,false,0,-1,GL_RGBA16F,1)),new FramebufferSource.Attachment(depth,false,0,-1,GL_DEPTH24_STENCIL8,1));
            var pipeline=pipeline("reference_multisample","#version 330\nout vec4 Color;void main(){Color=vec4(4.0,2.0,0.5,1.0);}");
            try(var reference=new ReferenceRenderTarget("Multisample reference",surface)){
                try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Native multisample source draw",reference.getColorTextureView(),OptionalInt.of(0),reference.getDepthTextureView(),OptionalDouble.of(0.25))){pass.setPipeline(pipeline);pass.draw(0,3);}
                var resolved=reference.getColorTexture();check(pixels(GL_TEXTURE_2D,((GlTexture)resolved).glId(),64)[0]==4f,"Renderbuffer references must resolve multisample HDR color");
                RenderSystem.getDevice().createCommandEncoder().clearColorTexture(resolved,0xff00ff00);
                check(pixels(GL_TEXTURE_2D,((GlTexture)reference.getColorTexture()).glId(),64)[1]==1f,"Native texture clears must write through to multisample renderbuffer owners");
                var depthReference=reference.getDepthTexture();
                int previousMask=glGetInteger(GL_STENCIL_WRITEMASK);boolean previousScissor=glIsEnabled(GL_SCISSOR_TEST);
                GlStateManager._stencilMask(0);GlStateManager._enableScissorTest();GlStateManager._scissorBox(0,0,1,1);
                RenderSystem.getDevice().createCommandEncoder().clearStencilTexture(depthReference,7);
                check(glGetInteger(GL_STENCIL_WRITEMASK)==0 && glIsEnabled(GL_SCISSOR_TEST),"Texture stencil clears must restore their caller's write mask and clip state");
                GlStateManager._stencilMask(previousMask);if(previousScissor)GlStateManager._enableScissorTest();else GlStateManager._disableScissorTest();
                RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depthReference,0.75);
                GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,fbo);
                try(var stack=MemoryStack.stackPush();var pack=PixelPackScope.open()){
                    // Resolve through the retained reference for portable CPU inspection of multisample storage.
                    var view=reference.getDepthTexture();int previous=glGetInteger(GL_TEXTURE_BINDING_2D);GlStateManager._bindTexture(((GlTexture)view).glId());
                    try{
                        var stencil=stack.mallocInt(16);glGetTexImage(GL_TEXTURE_2D,0,GL_DEPTH_STENCIL,GL_UNSIGNED_INT_24_8,stencil);
                        check((stencil.get(0)&255)==7 && (stencil.get(15)&255)==7,"Native multisample depth writes must preserve the full stencil component; got "+(stencil.get(0)&255)+","+(stencil.get(15)&255));
                        var values=stack.mallocFloat(16);glGetTexImage(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT,GL_FLOAT,values);
                        check(java.lang.Math.abs(values.get(0)-0.75f)<0.000001f,"Native depth and stencil reference writes must reach multisample storage");
                    }finally{GlStateManager._bindTexture(previous);}
                }
            }
            check(glIsRenderbuffer(color) && glIsRenderbuffer(depth),"Closing multisample proxy views must retain original renderbuffer ownership");
        }finally{if(surface!=null)surface.alive=false;GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,read);GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);glBindRenderbuffer(GL_RENDERBUFFER,rboBinding);glDeleteFramebuffers(fbo);glDeleteRenderbuffers(color);glDeleteRenderbuffers(depth);}
    }
    public static int run(){mrtAndRenderbuffer();arrayLayer();multisampleAndStencil();check(glGetError()==GL_NO_ERROR,"Framebuffer reference integration must leave no GL errors");return checks;}
}
