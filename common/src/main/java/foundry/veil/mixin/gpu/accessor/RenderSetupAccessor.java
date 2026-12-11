package foundry.veil.mixin.gpu.accessor;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderSetup.class)
public interface RenderSetupAccessor {
    @Accessor("layeringTransform") LayeringTransform veil$getLayeringTransform();
    @Accessor("textureTransform") TextureTransform veil$getTextureTransform();
}
