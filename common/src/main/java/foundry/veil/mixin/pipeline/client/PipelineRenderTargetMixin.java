package foundry.veil.mixin.pipeline.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.ext.RenderTargetExtension;
import foundry.veil.port.FramebufferTargetOverride;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Advanced framebuffer selection delegates to the native attachment/lifetime bridge. */
@Mixin(RenderTarget.class)
public abstract class PipelineRenderTargetMixin implements RenderTargetExtension {
    @Unique private AdvancedFbo veil$wrapper;
    @Override public void veil$setWrapper(@Nullable AdvancedFbo fbo){
        ((FramebufferTargetOverride)this).veil$targetOverride(fbo==null?null:fbo.toRenderTarget());veil$wrapper=fbo;
    }
    @Override public int veil$getTexture(int buffer){
        if(((FramebufferTargetOverride)this).veil$targetOverride()==null || veil$wrapper==null || !veil$wrapper.isColorTextureAttachment(buffer))return 0;
        return veil$wrapper.getColorTextureAttachment(buffer).getId();
    }
}
