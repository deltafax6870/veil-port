package foundry.veil.impl.client.render.framebuffer;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.api.client.render.VeilRenderBridge;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.client.render.framebuffer.AdvancedFboAttachment;
import net.minecraft.client.Minecraft;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static org.lwjgl.opengl.ARBDirectStateAccess.glTextureParameteri;
import static org.lwjgl.opengl.GL11C.GL_OUT_OF_MEMORY;
import static org.lwjgl.opengl.GL30C.*;

/**
 * Default implementation of {@link AdvancedFbo}.
 *
 * @author Ocelot
 */
@ApiStatus.Internal
public abstract class AdvancedFboImpl implements AdvancedFbo {

    protected static final Map<Integer, String> ERRORS = Map.of(
            GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT, "GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT",
            GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT, "GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT",
            GL_FRAMEBUFFER_INCOMPLETE_DRAW_BUFFER, "GL_FRAMEBUFFER_INCOMPLETE_DRAW_BUFFER",
            GL_FRAMEBUFFER_INCOMPLETE_READ_BUFFER, "GL_FRAMEBUFFER_INCOMPLETE_READ_BUFFER",
            GL_FRAMEBUFFER_UNSUPPORTED, "GL_FRAMEBUFFER_UNSUPPORTED",
            GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE, "GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE",
            GL_FRAMEBUFFER_UNDEFINED, "GL_FRAMEBUFFER_UNDEFINED",
            GL_OUT_OF_MEMORY, "GL_OUT_OF_MEMORY"
    );

    public static final Supplier<AdvancedFbo> MAIN_WRAPPER = Suppliers.memoize(() -> VeilRenderBridge.wrap(Minecraft.getInstance()::getMainRenderTarget));

    protected int id;
    protected final int width;
    protected final int height;
    protected final AdvancedFboAttachment[] colorAttachments;
    protected final AdvancedFboAttachment depthAttachment;
    protected final boolean hasStencil;
    protected final String debugLabel;
    protected final int clearMask;
    protected final int[] drawBuffers;
    protected int[] currentDrawBuffers;
    protected final Supplier<Wrapper> wrapper;
    private Wrapper wrapperView;

    public AdvancedFboImpl(int width, int height, AdvancedFboAttachment[] colorAttachments, @Nullable AdvancedFboAttachment depthAttachment, @Nullable String debugLabel) {
        this.id = -1;
        this.width = width;
        this.height = height;
        this.colorAttachments = colorAttachments;
        this.depthAttachment = depthAttachment;
        this.hasStencil = depthAttachment != null && (depthAttachment.getFormat() == GL_DEPTH_STENCIL || depthAttachment.getFormat() == GL_DEPTH24_STENCIL8 || depthAttachment.getFormat() == GL_DEPTH32F_STENCIL8);
        this.debugLabel = debugLabel;

        int mask = 0;
        if (this.hasColorAttachment(0)) {
            mask |= GL_COLOR_BUFFER_BIT;
        }
        if (this.hasDepthAttachment()) {
            mask |= GL_DEPTH_BUFFER_BIT;
        }
        if (this.hasStencilAttachment()) {
            mask |= GL_STENCIL_BUFFER_BIT;
        }
        this.clearMask = mask;
        this.drawBuffers = IntStream.range(0, this.colorAttachments.length)
                .map(i -> GL_COLOR_ATTACHMENT0 + i)
                .toArray();
        this.wrapper=()->{
            if(this.wrapperView==null || this.wrapperView.isClosed())this.wrapperView=new Wrapper(this);
            return this.wrapperView;
        };
    }

    @Override
    public void bind(boolean setViewport) {
        GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER, this.id);
        if (setViewport) {
            GlStateManager._viewport(0, 0, this.width, this.height);
        }
    }

    @Override
    public void bindDraw(boolean setViewport) {
        GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER, this.id);
        if (setViewport) {
            GlStateManager._viewport(0, 0, this.width, this.height);
        }
    }

    @Override
    public void free() {
        if (this.id == -1) {
            return;
        }
        if(this.wrapperView!=null){this.wrapperView.close();this.wrapperView=null;}
        glDeleteFramebuffers(this.id);
        this.id = -1;
        for (AdvancedFboAttachment attachment : this.colorAttachments) {
            attachment.free();
        }
        if (this.depthAttachment != null) {
            this.depthAttachment.free();
        }
    }

    @Override
    public int getId() {
        return this.id;
    }

    @Override
    public int getWidth() {
        return this.width;
    }

    @Override
    public int getHeight() {
        return this.height;
    }

    @Override
    public int getColorAttachments() {
        return this.colorAttachments.length;
    }

    @Override
    public int getClearMask() {
        return this.clearMask;
    }

    @Override
    public int[] getDrawBuffers() {
        return this.drawBuffers;
    }

    @Override
    public boolean hasColorAttachment(int attachment) {
        return attachment >= 0 && attachment < this.colorAttachments.length;
    }

    @Override
    public boolean hasDepthAttachment() {
        return this.depthAttachment != null;
    }

    @Override
    public boolean hasStencilAttachment() {
        return this.hasStencil;
    }

    @Override
    public AdvancedFboAttachment getColorAttachment(int attachment) {
        Validate.isTrue(this.hasColorAttachment(attachment), "Color attachment " + attachment + " does not exist.");
        return this.colorAttachments[attachment];
    }

    @Override
    public AdvancedFboAttachment getDepthAttachment() {
        return Objects.requireNonNull(this.depthAttachment, "Depth attachment does not exist.");
    }

    @Override
    public @Nullable String getDebugLabel() {
        return this.debugLabel;
    }

    @Override
    public Wrapper toRenderTarget() {
        return this.wrapper.get();
    }

    @ApiStatus.Internal
    public static Builder copy(RenderTarget parent) {
        if (parent instanceof Wrapper wrapper) {
            AdvancedFbo fbo = wrapper.fbo();
            return new Builder(fbo.getWidth(), fbo.getHeight()).addAttachments(fbo);
        }
        return new Builder(parent.width, parent.height).addAttachments(parent);
    }

    /**
     * A vanilla {@link RenderTarget} wrapper of the {@link AdvancedFboImpl}.
     *
     * @author Ocelot
     * @see AdvancedFbo
     * @since 3.0.0
     */
    public static class Wrapper extends foundry.veil.port.ReferenceRenderTarget {
        private final AdvancedFboImpl fbo;
        private Wrapper(AdvancedFboImpl fbo) {
            super(fbo.debugLabel==null?"Veil framebuffer reference":fbo.debugLabel,new FramebufferAdapter(fbo));this.fbo=fbo;
        }
        public void setFilterMode(int filter) {
            if(filter!=GL_NEAREST && filter!=GL_LINEAR)throw new IllegalArgumentException("Framebuffer filtering must be nearest or linear");
            for(int i=0;i<fbo.getColorAttachments();i++)if(fbo.isColorTextureAttachment(i)) {
                var texture=fbo.getColorTextureAttachment(i);texture.setFilter(filter==GL_LINEAR,false);
            }
        }
        public void setClearColor(float red,float green,float blue,float alpha) {
            foundry.veil.port.NativeRenderTargets.setClearColor(this,red,green,blue,alpha);
        }
        public void clear(boolean clearError) {
            var color=foundry.veil.port.NativeRenderTargets.clearColor(this);
            fbo.clear(color.red(),color.green(),color.blue(),color.alpha(),fbo.getClearMask());
            if(clearError)org.lwjgl.opengl.GL11C.glGetError();
        }
        public int getColorTextureId(){return foundry.veil.port.NativeRenderTargets.colorTexture(this);}
        public int getDepthTextureId(){return foundry.veil.port.NativeRenderTargets.depthTexture(this);}
        public void bindRead(){var texture=getColorTexture();if(texture!=null){int target=(texture.usage()&com.mojang.blaze3d.textures.GpuTexture.USAGE_CUBEMAP_COMPATIBLE)!=0?org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP:GL_TEXTURE_2D;
            if(target==GL_TEXTURE_2D)GlStateManager._bindTexture(foundry.veil.port.NativeRenderTargets.textureId(texture));else org.lwjgl.opengl.GL11C.glBindTexture(target,foundry.veil.port.NativeRenderTargets.textureId(texture));}}
        public void unbindRead(){var texture=getColorTexture();if(texture!=null && (texture.usage()&com.mojang.blaze3d.textures.GpuTexture.USAGE_CUBEMAP_COMPATIBLE)!=0)org.lwjgl.opengl.GL11C.glBindTexture(org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP,0);else GlStateManager._bindTexture(0);}
        public void bindWrite(boolean viewport){if(isClosed())throw new IllegalStateException("Framebuffer reference target is closed");fbo.bind(viewport);}
        public AdvancedFboImpl fbo(){return fbo;}
    }

    private static final class FramebufferAdapter implements foundry.veil.port.FramebufferSource {
        private final AdvancedFboImpl fbo;
        private final java.util.IdentityHashMap<AdvancedFboAttachment,Attachment> descriptions=new java.util.IdentityHashMap<>();
        private java.util.List<Attachment> colors=java.util.List.of();
        FramebufferAdapter(AdvancedFboImpl fbo){this.fbo=fbo;}
        public boolean alive(){return fbo.id!=-1;}
        public int framebuffer(){return fbo.id;}
        public int width(){return fbo.width;}
        public int height(){return fbo.height;}
        public boolean stencil(){return fbo.hasStencil;}
        private Attachment description(AdvancedFboAttachment attachment){
            int id,layer=-1,levels=1;
            boolean texture=attachment instanceof foundry.veil.api.client.render.framebuffer.AdvancedFboTextureAttachment;
            if(texture){
                var image=(foundry.veil.api.client.render.framebuffer.AdvancedFboTextureAttachment)attachment;
                id=image.getId();levels=image.getLevels();
                if(image instanceof AdvancedFboMutableTextureAttachment mutable)layer=mutable.getLayer();
            }else id=((foundry.veil.api.client.render.framebuffer.AdvancedFboRenderAttachment)attachment).getId();
            var previous=descriptions.get(attachment);
            if(previous!=null && previous.id()==id && previous.layer()==layer && previous.internalFormat()==attachment.getFormat() && previous.levels()==levels)return previous;
            int target=texture?((foundry.veil.api.client.render.framebuffer.AdvancedFboTextureAttachment)attachment).getTextureTarget():0;
            var value=new Attachment(id,texture,target,layer,attachment.getFormat(),levels);descriptions.put(attachment,value);return value;
        }
        public java.util.List<Attachment> colors(){
            boolean changed=colors.size()!=fbo.colorAttachments.length;
            if(!changed)for(int i=0;i<colors.size();i++)if(!colors.get(i).equals(description(fbo.colorAttachments[i]))){changed=true;break;}
            if(changed){var values=new java.util.ArrayList<Attachment>(fbo.colorAttachments.length);for(var value:fbo.colorAttachments)values.add(description(value));colors=java.util.List.copyOf(values);}
            return colors;
        }
        public Attachment depth(){return fbo.depthAttachment==null?null:description(fbo.depthAttachment);}
        public int[] drawBuffers(){return fbo.currentDrawBuffers==null?fbo.drawBuffers:fbo.currentDrawBuffers;}
    }
}
