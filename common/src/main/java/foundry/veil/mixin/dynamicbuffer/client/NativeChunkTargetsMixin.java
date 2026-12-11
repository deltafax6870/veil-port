package foundry.veil.mixin.dynamicbuffer.client;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.textures.GpuSampler;
import foundry.veil.Veil;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.port.FramebufferTargetOverride;
import net.minecraft.client.renderer.chunk.*;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(ChunkSectionsToRender.class)
public abstract class NativeChunkTargetsMixin {
    @WrapMethod(method="renderGroup")
    private void veil$chunkTargets(ChunkSectionLayerGroup group,GpuSampler sampler,Operation<Void> original){
        var manager=VeilRenderSystem.renderer().getDynamicBufferManger();
        if(!manager.isEnabled()){original.call(group,sampler);return;}
        var target=group.outputTarget();var override=(FramebufferTargetOverride)target;var previous=override.veil$targetOverride();
        var fbo=manager.getFramebuffer(Veil.veilPath("dynamic_terrain_"+group.label()),target);
        override.veil$targetOverride(fbo.toRenderTarget());
        try{original.call(group,sampler);}finally{override.veil$targetOverride(previous);}
    }
}
