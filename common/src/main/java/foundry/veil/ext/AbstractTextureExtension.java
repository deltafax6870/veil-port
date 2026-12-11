package foundry.veil.ext;

import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import foundry.veil.port.NativeRenderTargets;

/** Native textures and Veil's extended GL resources expose the same sampling identity. */
public interface AbstractTextureExtension {
    default int getTextureTarget() {
        GpuTexture texture = ((AbstractTexture) this).getTexture();
        return (texture.usage() & GpuTexture.USAGE_CUBEMAP_COMPATIBLE) != 0
                ? org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP : org.lwjgl.opengl.GL11C.GL_TEXTURE_2D;
    }
    default int getTextureId() {
        return NativeRenderTargets.textureId(((AbstractTexture) this).getTexture());
    }
    static int textureId(AbstractTexture texture) { return ((AbstractTextureExtension) texture).getTextureId(); }
    static int missingTextureId() {
        return textureId(net.minecraft.client.Minecraft.getInstance().getTextureManager()
                .getTexture(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()));
    }
}
