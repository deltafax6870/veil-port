package foundry.veil.mixin.dynamicbuffer.client;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import foundry.veil.Veil;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.port.FramebufferTargetOverride;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.ParticleFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(ParticleFeatureRenderer.class)
public abstract class NativeParticleTargetsMixin {
    @WrapMethod(method="render") private void veil$particleTargets(SubmitNodeCollection collection,boolean translucent,Operation<Void> original){
        var manager=VeilRenderSystem.renderer().getDynamicBufferManger();if(!manager.isEnabled()){original.call(collection,translucent);return;}
        var client=Minecraft.getInstance();var main=client.getMainRenderTarget();var particle=client.levelRenderer.getParticlesTarget();
        var first=(FramebufferTargetOverride)main;var firstSaved=first.veil$targetOverride();
        var second=particle==null?null:(FramebufferTargetOverride)particle;var secondSaved=second==null?null:second.veil$targetOverride();
        try{
            first.veil$targetOverride(manager.getFramebuffer(Veil.veilPath("dynamic_particle_main"),main).toRenderTarget());
            if(second!=null)second.veil$targetOverride(manager.getFramebuffer(Veil.veilPath("dynamic_particle_translucent"),particle).toRenderTarget());
            original.call(collection,translucent);
        }finally{first.veil$targetOverride(firstSaved);if(second!=null)second.veil$targetOverride(secondSaved);}
    }
}
