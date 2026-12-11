package foundry.veil.mixin.pipeline.client;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(Minecraft.class)
public abstract class PipelineMinecraftMixin {
    @WrapOperation(method="renderFrame",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"))
    private void veil$frame(GameRenderer renderer,DeltaTracker delta,boolean advance,Operation<Void> original){
        VeilRenderSystem.beginFrame();try{original.call(renderer,delta,advance);}finally{VeilRenderSystem.endFrame();}
    }
}
