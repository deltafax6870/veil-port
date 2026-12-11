package foundry.veil.mixin.gpu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import foundry.veil.port.FramebufferTargetOverride;
import foundry.veil.port.ReferenceRenderTarget;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=RenderTarget.class,remap=false)
public abstract class TargetOverrideMixin implements FramebufferTargetOverride {
    @Shadow public int width;
    @Shadow public int height;
    @Shadow @Final @Mutable public boolean useDepth;
    @Shadow @Final @Mutable public boolean useStencil;
    @Unique private RenderTarget veil$target;
    @Unique private int veil$width,veil$height;
    @Unique private boolean veil$depth,veil$stencil;
    @Override public RenderTarget veil$targetOverride(){return veil$target;}
    @Override public void veil$targetOverride(RenderTarget target){
        RenderSystem.assertOnRenderThread();
        if((Object)this instanceof ReferenceRenderTarget reference && reference.isClosed())throw new IllegalStateException("Framebuffer reference target is closed");
        var seen=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<RenderTarget,Boolean>());
        RenderTarget cursor=target;
        while(cursor!=null){if(cursor==(Object)this || !seen.add(cursor))throw new IllegalArgumentException("Framebuffer overrides cannot form a cycle");cursor=((FramebufferTargetOverride)cursor).veil$targetOverride();}
        if(veil$target==null && target!=null){veil$width=width;veil$height=height;veil$depth=useDepth;veil$stencil=useStencil;}
        if(veil$target!=null && target==null){width=veil$width;height=veil$height;useDepth=veil$depth;useStencil=veil$stencil;}
        veil$target=target;
        if(target!=null){width=target.width;height=target.height;useDepth=target.useDepth;useStencil=target.useStencil;}
    }
    @Inject(method="getColorTexture",at=@At("HEAD"),cancellable=true)
    private void veil$color(CallbackInfoReturnable<GpuTexture> cir){if(veil$target!=null)cir.setReturnValue(veil$target.getColorTexture());}
    @Inject(method="getDepthTexture",at=@At("HEAD"),cancellable=true)
    private void veil$depth(CallbackInfoReturnable<GpuTexture> cir){if(veil$target!=null)cir.setReturnValue(veil$target.getDepthTexture());}
    @Inject(method="getColorTextureView",at=@At("HEAD"),cancellable=true)
    private void veil$colorView(CallbackInfoReturnable<GpuTextureView> cir){if(veil$target!=null)cir.setReturnValue(veil$target.getColorTextureView());}
    @Inject(method="getDepthTextureView",at=@At("HEAD"),cancellable=true)
    private void veil$depthView(CallbackInfoReturnable<GpuTextureView> cir){if(veil$target!=null)cir.setReturnValue(veil$target.getDepthTextureView());}
    @Inject(method="destroyBuffers",at=@At("HEAD"))
    private void veil$detachBeforeStorageChange(CallbackInfo ci){if(veil$target!=null)veil$targetOverride(null);}
    @WrapMethod(method="copyDepthFrom")
    private void veil$copyDepth(RenderTarget source,Operation<Void> original){
        if(veil$target==null && ((FramebufferTargetOverride)source).veil$targetOverride()==null && !((Object)this instanceof ReferenceRenderTarget) && !(source instanceof ReferenceRenderTarget)){original.call(source);return;}
        var destination=(RenderTarget)(Object)this;var from=source.getDepthTexture();var to=destination.getDepthTexture();
        if(from==null || to==null)throw new IllegalStateException("Depth copies require live source and destination depth attachments");
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(from,to,0,0,0,0,0,destination.width,destination.height);
    }
    @WrapMethod(method="blitToScreen")
    private void veil$present(Operation<Void> original){
        if(veil$target!=null)veil$target.blitToScreen();else{if((Object)this instanceof ReferenceRenderTarget reference)reference.getColorTextureView();original.call();}
    }
    @WrapMethod(method="blitAndBlendToTexture")
    private void veil$blend(GpuTextureView output,Operation<Void> original){
        if(veil$target!=null)veil$target.blitAndBlendToTexture(output);else{if((Object)this instanceof ReferenceRenderTarget reference)reference.getColorTextureView();original.call(output);}
    }
}
