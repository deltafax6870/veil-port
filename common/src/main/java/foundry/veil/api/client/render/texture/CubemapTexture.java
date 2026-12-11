package foundry.veil.api.client.render.texture;

import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.ext.AbstractTextureExtension;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.Direction;

import static org.lwjgl.opengl.ARBDirectStateAccess.glTextureParameteri;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL13C.*;

/**
 * {@link AbstractTexture} implementation for using a cubemap texture.
 *
 * @author Ocelot
 */
public abstract class CubemapTexture extends GlTextureResource {

    /**
     * Converts the {@link Direction} value to the correct GL cubemap enum.
     *
     * @param direction The direction to convert
     * @return The OpenGL enum
     */
    public static int getGlFace(Direction direction) {
        return switch (direction) {
            case DOWN -> GL_TEXTURE_CUBE_MAP_NEGATIVE_Y;
            case UP -> GL_TEXTURE_CUBE_MAP_POSITIVE_Y;
            case NORTH -> GL_TEXTURE_CUBE_MAP_NEGATIVE_Z;
            case SOUTH -> GL_TEXTURE_CUBE_MAP_POSITIVE_Z;
            case WEST -> GL_TEXTURE_CUBE_MAP_NEGATIVE_X;
            case EAST -> GL_TEXTURE_CUBE_MAP_POSITIVE_X;
        };
    }

    protected CubemapTexture() { super(GL_TEXTURE_CUBE_MAP); }
}
