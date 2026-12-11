package foundry.veil.mixin.rendertype.client;
import foundry.veil.api.client.registry.RenderTypeShardRegistry;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(RenderType.class)
public abstract class RenderTypeRegistryMixin {
    @Inject(method="<init>",at=@At("RETURN")) private void veil$registerStates(CallbackInfo ci){if(((Object)this).getClass()==RenderType.class)RenderTypeShardRegistry.inject((RenderType)(Object)this);}
}
