package foundry.veil.mixin.debug.client;
import foundry.veil.port.NativeTextureLabels;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(TextureManager.class)
public abstract class DebugTextureManagerMixin {
    @Inject(method="register",at=@At("TAIL")) private void veil$labelWhenAllocated(Identifier name,AbstractTexture texture,CallbackInfo ci){NativeTextureLabels.register(texture,name);}
}
