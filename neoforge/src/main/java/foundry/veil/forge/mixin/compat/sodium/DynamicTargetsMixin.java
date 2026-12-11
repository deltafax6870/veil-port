package foundry.veil.forge.mixin.compat.sodium;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.textures.GpuSampler;
import foundry.veil.Veil;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.framebuffer.FramebufferStack;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import org.spongepowered.asm.mixin.Mixin;
/** Sodium issues its own GL draws, so its terrain groups require the actual MRT binding too. */
@Mixin(value=SodiumWorldRenderer.class,remap=false)
public abstract class DynamicTargetsMixin {
    @WrapMethod(method="drawChunkLayer")
    private void veil$terrainTargets(ChunkSectionLayerGroup group,ChunkRenderMatrices matrices,double x,double y,double z,GpuSampler sampler,Operation<Void> original){
        var manager=VeilRenderSystem.renderer().getDynamicBufferManger();if(!manager.isEnabled()){original.call(group,matrices,x,y,z,sampler);return;}
        var name=Veil.veilPath("dynamic_sodium_"+group.label());var target=group.outputTarget();
        var override=(foundry.veil.port.FramebufferTargetOverride)target;var previous=override.veil$targetOverride();
        var fbo=manager.getFramebuffer(name,target);FramebufferStack.push(name);
        override.veil$targetOverride(fbo.toRenderTarget());
        try{original.call(group,matrices,x,y,z,sampler);}finally{override.veil$targetOverride(previous);FramebufferStack.pop(name);}
    }
}
