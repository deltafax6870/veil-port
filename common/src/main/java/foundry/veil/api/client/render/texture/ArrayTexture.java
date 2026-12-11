package foundry.veil.api.client.render.texture;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.ext.AbstractTextureExtension;
import foundry.veil.mixin.pipeline.accessor.PipelineNativeImageAccessor;
import net.minecraft.client.renderer.texture.AbstractTexture;

import static org.lwjgl.opengl.ARBDirectStateAccess.glTextureParameteri;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL14C.GL_TEXTURE_LOD_BIAS;
import static org.lwjgl.opengl.GL30C.GL_TEXTURE_2D_ARRAY;

public abstract class ArrayTexture extends GlTextureResource {

    private int width;
    private int height;

    protected void init(int format, int mipmapLevel, int width, int height, int depth) {
        RenderSystem.assertOnRenderThread();
        this.bind();
        if (mipmapLevel >= 0) {
            GlStateManager._texParameter(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAX_LEVEL, mipmapLevel);
            GlStateManager._texParameter(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_LOD, 0);
            GlStateManager._texParameter(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAX_LOD, mipmapLevel);
            org.lwjgl.opengl.GL11C.glTexParameterf(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_LOD_BIAS, 0.0F);
        }

        this.width = width;
        this.height = height;
        try (var unpack = foundry.veil.port.PixelUnpackScope.open()) {
            for (int i = 0; i <= mipmapLevel; i++) {
                glTexImage3D(GL_TEXTURE_2D_ARRAY, i, format, width >> i, height >> i, depth, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0L);
            }
        }
    }

    protected void upload(NativeImage... images) {
        this.bind();
        try (var unpack = foundry.veil.port.PixelUnpackScope.open()) {
            for (int i = 0; i < images.length; i++) {
                NativeImage image = images[i];
                if (image.getWidth() != this.width || image.getHeight() != this.height) {
                    throw new IllegalArgumentException("Image dimensions don't match");
                }
                glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, i, image.getWidth(), image.getHeight(), 1, com.mojang.blaze3d.opengl.GlConst.toGl(image.format()), GL_UNSIGNED_BYTE, ((PipelineNativeImageAccessor) (Object) image).getPixels());
            }
        }
    }

    protected ArrayTexture() { super(GL_TEXTURE_2D_ARRAY); }
}
