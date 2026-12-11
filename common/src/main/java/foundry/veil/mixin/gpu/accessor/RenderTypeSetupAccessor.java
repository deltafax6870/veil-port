package foundry.veil.mixin.gpu.accessor;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderType.class)
public interface RenderTypeSetupAccessor {
    @Accessor("name") String veil$getName();
    @Accessor("state") RenderSetup veil$getSetup();
}
