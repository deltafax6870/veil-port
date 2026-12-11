package foundry.veil.mixin.gpu;
import foundry.veil.port.NativePipelinePrograms;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ShaderManager.class)
public abstract class NativeShaderReloadMixin {
    @Inject(method="apply",at=@At("HEAD")) private void veil$sourcesReady(CallbackInfo ci){NativePipelinePrograms.sourcesPrepared();}
}
