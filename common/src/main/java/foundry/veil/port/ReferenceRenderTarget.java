package foundry.veil.port;

import com.mojang.blaze3d.opengl.DirectStateAccess;
import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.nio.ByteBuffer;
import java.util.*;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL13C.*;
import static org.lwjgl.opengl.GL30C.*;
import static org.lwjgl.opengl.GL32C.glFramebufferTexture;

/** Native views of an externally owned framebuffer, retaining MRT, HDR and source ownership. */
public class ReferenceRenderTarget extends RenderTarget implements AutoCloseable {
    private final FramebufferSource source;
    private FramebufferSource.Attachment colorSpec,depthSpec;
    private List<FramebufferSource.Attachment> allSpecs=List.of();
    private final IdentityHashMap<GpuTexture,Integer> siblings=new IdentityHashMap<>();
    private boolean closed;

    public ReferenceRenderTarget(String label,FramebufferSource source){
        super(label,source.depth()!=null,source.stencil());this.source=source;this.width=source.width();this.height=source.height();
        try{if(source.alive())refresh();}catch(Throwable failure){try{releaseReferences();}catch(Throwable cleanup){failure.addSuppressed(cleanup);}throw failure;}
    }
    private void alive(){RenderSystem.assertOnRenderThread();if(closed || !source.alive() || source.width()<=0 || source.height()<=0)throw new IllegalStateException("Framebuffer reference owner is no longer live");}
    private void refresh(){
        alive();var colors=List.copyOf(source.colors());var first=colors.isEmpty()?null:colors.getFirst();var depth=source.depth();
        if((depth!=null)!=useDepth || source.stencil()!=useStencil)throw new IllegalStateException("Framebuffer depth layout changed; recreate its reference target");
        if(!Objects.equals(first,colorSpec) || !Objects.equals(depth,depthSpec) || !colors.equals(allSpecs) || width!=source.width() || height!=source.height()){
            releaseReferences();colorSpec=first;depthSpec=depth;allSpecs=colors;this.width=source.width();this.height=source.height();
            if(first!=null){colorTexture=new SurfaceTexture(first,false);colorTextureView=new SurfaceView((SurfaceTexture)colorTexture);}
            if(depth!=null){depthTexture=new SurfaceTexture(depth,true);depthTextureView=new GlTextureViewAdapter((SurfaceTexture)depthTexture);}
        }
    }
    private boolean specAlive(FramebufferSource.Attachment spec,boolean depth){
        return !closed && source.alive() && Objects.equals(spec,depth?source.depth():(source.colors().isEmpty()?null:source.colors().getFirst()));
    }
    private RenderTarget override(){
        if(closed)throw new IllegalStateException("Framebuffer reference target is closed");
        return this instanceof FramebufferTargetOverride target?target.veil$targetOverride():null;
    }
    @Override public GpuTexture getColorTexture(){var target=override();if(target!=null)return target.getColorTexture();refresh();TextureReferenceAccess.read(colorTexture);return colorTexture;}
    @Override public GpuTextureView getColorTextureView(){var target=override();if(target!=null)return target.getColorTextureView();refresh();return colorTextureView;}
    @Override public GpuTexture getDepthTexture(){var target=override();if(target!=null)return target.getDepthTexture();refresh();TextureReferenceAccess.read(depthTexture);return depthTexture;}
    @Override public GpuTextureView getDepthTextureView(){var target=override();if(target!=null)return target.getDepthTextureView();refresh();return depthTextureView;}
    public int framebuffer(){var target=override();if(target!=null)return NativeRenderTargets.framebuffer(target);refresh();return source.framebuffer();}
    @Override public void resize(int width,int height){if(width!=source.width() || height!=source.height())throw new UnsupportedOperationException("Framebuffer size is controlled by its owner");refresh();}
    @Override public void createBuffers(int width,int height){resize(width,height);}
    @Override public void destroyBuffers(){throw new UnsupportedOperationException("Cannot destroy a framebuffer through a borrowed target");}
    private void releaseReferences(){
        if(colorTextureView!=null)colorTextureView.close();if(depthTextureView!=null)depthTextureView.close();
        if(colorTexture!=null)colorTexture.close();if(depthTexture!=null)depthTexture.close();
        colorTexture=null;colorTextureView=null;depthTexture=null;depthTextureView=null;
        siblings.values().forEach(GlStateManager::_glDeleteFramebuffers);siblings.clear();
    }
    public boolean isClosed(){return closed;}
    @Override public void close(){RenderSystem.assertOnRenderThread();if(!closed){if(this instanceof FramebufferTargetOverride target && target.veil$targetOverride()!=null)target.veil$targetOverride(null);closed=true;releaseReferences();}}

    private boolean ownDepth(GpuTexture depth){
        if(depth==depthTexture)return true;
        return depth!=null && depthSpec!=null && depthSpec.texture() && depthSpec.layer()<0 && depth instanceof GlTexture gl && gl.glId()==depthSpec.id();
    }
    private int framebuffer(GpuTexture depth){
        alive();if((depth==null && depthSpec==null) || ownDepth(depth))return source.framebuffer();
        var iterator=siblings.entrySet().iterator();while(iterator.hasNext()){var entry=iterator.next();if(entry.getKey()!=null && entry.getKey().isClosed()){glDeleteFramebuffers(entry.getValue());iterator.remove();}}
        int fbo=siblings.computeIfAbsent(depth,key->makeFramebuffer(allSpecs,key==null?null:description(key),0));
        int previous=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        try{GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,fbo);glDrawBuffers(source.drawBuffers());}
        finally{GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,previous);}
        return fbo;
    }
    public static boolean colorWritesOwner(GpuTextureView color){return color instanceof ReferenceRenderTarget.SurfaceView;}
    public static boolean depthWritesOwner(GpuTextureView color,GpuTexture depth){return color instanceof ReferenceRenderTarget.SurfaceView view && view.owner().ownDepth(depth);}
    private static FramebufferSource.Attachment description(GpuTexture texture){
        if(!(texture instanceof GlTexture gl))throw new UnsupportedOperationException("Framebuffer references require OpenGL textures");
        int target=(texture.usage()&GpuTexture.USAGE_CUBEMAP_COMPATIBLE)!=0?GL_TEXTURE_CUBE_MAP:GL_TEXTURE_2D;
        return new FramebufferSource.Attachment(gl.glId(),true,target,-1,GlConst.toGlInternalId(texture.getFormat()),texture.getMipLevels());
    }
    private class GlTextureViewAdapter extends GlTextureView {
        GlTextureViewAdapter(SurfaceTexture texture){super(texture,0,texture.getMipLevels());}
    }
    private final class SurfaceView extends GlTextureViewAdapter {
        SurfaceView(SurfaceTexture texture){super(texture);}
        ReferenceRenderTarget owner(){return ReferenceRenderTarget.this;}
        @Override public int getFbo(DirectStateAccess dsa,GpuTexture depth){return framebuffer(depth);}
    }

    private final class SurfaceTexture extends GlTexture implements ReferenceTexture {
        private final FramebufferSource.Attachment attachment;
        private final boolean depth,proxy;
        private int references;
        private boolean disposed;
        private final Map<Integer,Integer> surfaces=new HashMap<>();
        private final IdentityHashMap<GpuTexture,Integer> combinations=new IdentityHashMap<>();
        SurfaceTexture(FramebufferSource.Attachment attachment,boolean depth){
            super(15|(!needsProxy(attachment) && attachment.target()==GL_TEXTURE_CUBE_MAP?GpuTexture.USAGE_CUBEMAP_COMPATIBLE:0),
                    "Framebuffer reference",storageFormat(attachment),ReferenceRenderTarget.this.width,ReferenceRenderTarget.this.height,
                    !needsProxy(attachment) && attachment.target()==GL_TEXTURE_CUBE_MAP?6:1,attachment.levels(),
                    needsProxy(attachment)?allocate(storageFormat(attachment),ReferenceRenderTarget.this.width,ReferenceRenderTarget.this.height,attachment.levels()):attachment.id());
            this.attachment=attachment;this.depth=depth;this.proxy=needsProxy(attachment);
        }
        @Override public boolean isClosed(){return closed || !specAlive(attachment,depth) || getWidth(0)!=source.width() || getHeight(0)!=source.height();}
        private void check(){alive();if(isClosed())throw new IllegalStateException("Framebuffer attachment reference is stale");}
        @Override public void addViews(){check();references++;}
        @Override public void removeViews(){if(references<=0)throw new IllegalStateException("Unbalanced framebuffer texture view release");references--;if(closed && references==0)dispose();}
        @Override public void close(){RenderSystem.assertOnRenderThread();if(!closed){closed=true;if(references==0)dispose();}}
        private void dispose(){if(disposed)return;disposed=true;surfaces.values().forEach(GlStateManager::_glDeleteFramebuffers);combinations.values().forEach(GlStateManager::_glDeleteFramebuffers);if(proxy)GlStateManager._deleteTexture(id);}
        @Override public int getFbo(DirectStateAccess dsa,GpuTexture otherDepth){
            check();return combinations.computeIfAbsent(otherDepth,key->makeFramebuffer(depth?List.of():List.of(description(this)),depth?description(this):(key==null?null:description(key)),0));
        }
        @Override public void beforeRead(){check();if(proxy)copy(false);}
        @Override public void beforeWrite(){beforeRead();}
        @Override public void afterWrite(){check();if(proxy)copy(true);}
        private void copy(boolean toOwner){
            for(int mip=0;mip<getMipLevels();mip++){
                final int level=mip;
                int own=surfaces.computeIfAbsent(mip,key->makeFramebuffer(depth?List.of():List.of(description(this)),depth?description(this):null,level));
                int parent=mip==0?source.framebuffer():makeFramebuffer(depth?List.of():List.of(attachment),depth?attachment:null,mip);
                try{blit(toOwner?own:parent,toOwner?parent:own,Math.max(1,width>>mip),Math.max(1,height>>mip),depth?(GL_DEPTH_BUFFER_BIT|(getFormat().hasStencilAspect()?GL_STENCIL_BUFFER_BIT:0)):GL_COLOR_BUFFER_BIT);}
                finally{if(mip!=0)glDeleteFramebuffers(parent);}
            }
        }
    }
    private static boolean needsProxy(FramebufferSource.Attachment attachment){return !attachment.texture() || attachment.layer()>=0;}
    private static int binding(int target){return switch(target){case GL_TEXTURE_CUBE_MAP->GL_TEXTURE_BINDING_CUBE_MAP;case GL_TEXTURE_2D_ARRAY->GL_TEXTURE_BINDING_2D_ARRAY;default->GL_TEXTURE_BINDING_2D;};}
    private static TextureFormat storageFormat(FramebufferSource.Attachment attachment){
        if(attachment.id()<=0)throw new IllegalStateException("Framebuffer attachment has no live GL resource");
        int internal=attachment.internalFormat();
        if(attachment.texture()){
            int old=glGetInteger(binding(attachment.target()));
            try{
                if(attachment.target()==GL_TEXTURE_2D)GlStateManager._bindTexture(attachment.id());else glBindTexture(attachment.target(),attachment.id());
                int target=attachment.target()==GL_TEXTURE_CUBE_MAP?GL_TEXTURE_CUBE_MAP_POSITIVE_X:attachment.target();
                internal=glGetTexLevelParameteri(target,0,GL_TEXTURE_INTERNAL_FORMAT);
                if(internal==GL_RGBA)internal=GL_RGBA8;else if(internal==GL_RGB)internal=GL_RGB8;else if(internal==GL_RED)internal=GL_R8;else if(internal==GL_RG)internal=GL_RG8;else if(internal==GL_SRGB)internal=GL_SRGB8;else if(internal==GL_SRGB_ALPHA)internal=GL_SRGB8_ALPHA8;
                else if(internal==GL_DEPTH_COMPONENT){int bits=glGetTexLevelParameteri(target,0,GL_TEXTURE_DEPTH_SIZE);internal=glGetTexLevelParameteri(target,0,GL_TEXTURE_DEPTH_TYPE)==GL_FLOAT?GL_DEPTH_COMPONENT32F:bits<=16?GL_DEPTH_COMPONENT16:bits<=24?GL_DEPTH_COMPONENT24:GL_DEPTH_COMPONENT32;}
            }finally{if(attachment.target()==GL_TEXTURE_2D)GlStateManager._bindTexture(old);else glBindTexture(attachment.target(),old);}
        }
        else {
            int old=glGetInteger(GL_RENDERBUFFER_BINDING);
            try{glBindRenderbuffer(GL_RENDERBUFFER,attachment.id());internal=glGetRenderbufferParameteri(GL_RENDERBUFFER,GL_RENDERBUFFER_INTERNAL_FORMAT);}
            finally{glBindRenderbuffer(GL_RENDERBUFFER,old);}
        }
        return NativeTextureFormats.fromGl(internal);
    }
    private static int allocate(TextureFormat format,int width,int height,int levels){
        int old=glGetInteger(GL_TEXTURE_BINDING_2D),texture=GlStateManager._genTexture();boolean success=false;
        try{
            GlStateManager._bindTexture(texture);
            try(var unpack=PixelUnpackScope.open()){
                for(int mip=0;mip<levels;mip++)glTexImage2D(GL_TEXTURE_2D,mip,GlConst.toGlInternalId(format),Math.max(1,width>>mip),Math.max(1,height>>mip),0,GlConst.toGlExternalId(format),GlConst.toGlType(format),(ByteBuffer)null);
            }
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAX_LEVEL,levels-1);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
            if(glGetTexLevelParameteri(GL_TEXTURE_2D,0,GL_TEXTURE_WIDTH)!=width)throw new IllegalStateException("Could not allocate framebuffer reference storage");
            success=true;return texture;
        }finally{GlStateManager._bindTexture(old);if(!success)GlStateManager._deleteTexture(texture);}
    }
    private static void attach(int point,FramebufferSource.Attachment attachment,int level){
        if(attachment.texture()){
            if(attachment.layer()>=0)glFramebufferTextureLayer(GL_FRAMEBUFFER,point,attachment.id(),level,attachment.layer());
            else glFramebufferTexture(GL_FRAMEBUFFER,point,attachment.id(),level);
        }else glFramebufferRenderbuffer(GL_FRAMEBUFFER,point,GL_RENDERBUFFER,attachment.id());
    }
    private static int makeFramebuffer(List<FramebufferSource.Attachment> colors,FramebufferSource.Attachment depth,int level){
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),fbo=glGenFramebuffers();boolean success=false;
        try{
            GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER,fbo);
            for(int i=0;i<colors.size();i++)attach(GL_COLOR_ATTACHMENT0+i,colors.get(i),level);
            if(depth!=null)attach(depth.internalFormat()==GL_DEPTH_STENCIL || depth.internalFormat()==GL_DEPTH24_STENCIL8 || depth.internalFormat()==GL_DEPTH32F_STENCIL8?GL_DEPTH_STENCIL_ATTACHMENT:GL_DEPTH_ATTACHMENT,depth,level);
            if(colors.isEmpty()){glDrawBuffer(GL_NONE);glReadBuffer(GL_NONE);}else{int[] buffers=new int[colors.size()];for(int i=0;i<buffers.length;i++)buffers[i]=GL_COLOR_ATTACHMENT0+i;glDrawBuffers(buffers);glReadBuffer(GL_COLOR_ATTACHMENT0);}
            if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("Framebuffer reference attachments are incomplete");
            success=true;return fbo;
        }finally{GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,read);GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);if(!success)glDeleteFramebuffers(fbo);}
    }
    private static void blit(int source,int target,int width,int height,int mask){
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);boolean scissor=glIsEnabled(GL_SCISSOR_TEST);
        int sourceRead=GL_NONE;int[] targetDraw=null;
        try{
            GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,source);GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);GlStateManager._disableScissorTest();
            if((mask&GL_COLOR_BUFFER_BIT)!=0){
                sourceRead=glGetInteger(GL_READ_BUFFER);glReadBuffer(GL_COLOR_ATTACHMENT0);
                int count=glGetInteger(GL_MAX_DRAW_BUFFERS);targetDraw=new int[count];for(int i=0;i<count;i++)targetDraw[i]=glGetInteger(GL_DRAW_BUFFER0+i);
                glDrawBuffer(GL_COLOR_ATTACHMENT0);
            }
            glBlitFramebuffer(0,0,width,height,0,0,width,height,mask,GL_NEAREST);
        }finally{
            if((mask&GL_COLOR_BUFFER_BIT)!=0){glReadBuffer(sourceRead);if(targetDraw!=null)glDrawBuffers(targetDraw);}
            GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER,read);GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
            if(scissor)GlStateManager._enableScissorTest();else GlStateManager._disableScissorTest();
        }
    }
}
