package foundry.veil.mixin.pipeline.client;

import foundry.veil.ext.AbstractTextureExtension;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractTexture.class)
public class PipelineAbstractTextureMixin implements AbstractTextureExtension {
    @Override
    public int getTextureTarget() {
        var texture = ((AbstractTexture) (Object) this).getTexture();
        return (texture.usage() & com.mojang.blaze3d.textures.GpuTexture.USAGE_CUBEMAP_COMPATIBLE) != 0
                ? org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP : org.lwjgl.opengl.GL11C.GL_TEXTURE_2D;
    }
}
