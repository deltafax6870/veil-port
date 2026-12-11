package foundry.veil.mixin.debug.client;
import com.mojang.blaze3d.shaders.GpuDebugOptions;
import foundry.veil.Veil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(targets="com.mojang.blaze3d.opengl.GlDevice",remap=false)
public abstract class DebugMinecraftMixin {
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static GpuDebugOptions veil$debugOptions(GpuDebugOptions original){return Veil.DEBUG?new GpuDebugOptions(100,true,true):original;}
}
