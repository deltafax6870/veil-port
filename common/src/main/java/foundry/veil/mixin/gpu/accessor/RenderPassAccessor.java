package foundry.veil.mixin.gpu.accessor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderPassBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(value=RenderPass.class,remap=false)
public interface RenderPassAccessor {
    @Accessor("backend") RenderPassBackend veil$getBackend();
}
