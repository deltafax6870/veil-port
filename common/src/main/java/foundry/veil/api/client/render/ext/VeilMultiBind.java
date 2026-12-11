package foundry.veil.api.client.render.ext;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.Veil;
import foundry.veil.api.client.render.GpuVendor;
import foundry.veil.api.client.render.VeilRenderSystem;
import org.lwjgl.opengl.ARBMultiBind;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;

import java.nio.IntBuffer;

import static org.lwjgl.opengl.ARBMultiBind.glBindSamplers;
import static org.lwjgl.opengl.ARBMultiBind.glBindTextures;
import static org.lwjgl.opengl.GL11C.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11C.glBindTexture;
import static org.lwjgl.opengl.GL13C.GL_TEXTURE0;
import static org.lwjgl.opengl.GL33C.glBindSampler;

/**
 * Provides access to {@link ARBMultiBind} functionality for all platforms.
 *
 * @author Ocelot
 */
public enum VeilMultiBind {
    LEGACY {
        @Override
        public void bindTextures(int first, IntBuffer targets, IntBuffer textures) {
            int activeTexture = org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL13C.GL_ACTIVE_TEXTURE);
            for (int i = 0; i < textures.limit(); i++) {
                GlStateManager._activeTexture(GL_TEXTURE0 + first + i);
                int texture = textures.get(i);
                int target = targets.get(i);
                if (target == GL_TEXTURE_2D && first + i < 12) {
                    GlStateManager._bindTexture(texture);
                } else {
                    glBindTexture(target, texture);
                }
            }
            GlStateManager._activeTexture(activeTexture);
        }

        @Override
        public void bindTextures(int first, int[] targets, int[] textures) {
            int activeTexture = org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL13C.GL_ACTIVE_TEXTURE);
            for (int i = 0; i < textures.length; i++) {
                GlStateManager._activeTexture(GL_TEXTURE0 + first + i);
                int texture = textures[i];
                int target = targets[i];
                if (target == GL_TEXTURE_2D && first + i < 12) {
                    GlStateManager._bindTexture(texture);
                } else {
                    glBindTexture(target, texture);
                }
            }
            GlStateManager._activeTexture(activeTexture);
        }

        @Override
        public void bindSamplers(int first, IntBuffer samplers) {
            for (int i = 0; i < samplers.limit(); i++) {
                glBindSampler(first + i, samplers.get(i));
            }
        }

        @Override
        public void bindSamplers(int first, int... samplers) {
            for (int i = 0; i < samplers.length; i++) {
                glBindSampler(first + i, samplers[i]);
            }
        }
    },
    SUPPORTED {
        @Override
        public void bindTextures(int first, IntBuffer targets, IntBuffer textures) {
            glBindTextures(first,textures);
            int active=org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL13C.GL_ACTIVE_TEXTURE);
            try{for(int i=0;i<textures.remaining() && first+i<12;i++)if(targets.get(targets.position()+i)==GL_TEXTURE_2D){
                GlStateManager._activeTexture(GL_TEXTURE0+first+i);GlStateManager._bindTexture(textures.get(textures.position()+i));
            }}finally{GlStateManager._activeTexture(active);}
        }
        @Override public void bindTextures(int first,int[] targets,int[] textures){
            glBindTextures(first,textures);
            int active=org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL13C.GL_ACTIVE_TEXTURE);
            try{for(int i=0;i<textures.length && first+i<12;i++)if(targets[i]==GL_TEXTURE_2D){
                GlStateManager._activeTexture(GL_TEXTURE0+first+i);GlStateManager._bindTexture(textures[i]);
            }}finally{GlStateManager._activeTexture(active);}
        }

        @Override
        public void bindSamplers(int first, IntBuffer samplers) {
            glBindSamplers(first, samplers);
        }

        @Override
        public void bindSamplers(int first, int... samplers) {
            glBindSamplers(first, samplers);
        }
    };

    private static VeilMultiBind multiBind;

    /**
     * Binds the specified texture ids to sequential texture units and invalidates the GLStateManager.
     *
     * @param first    The first unit to bind to
     * @param targets  The texture targets
     * @param textures The textures to bind
     * @since 3.6.0
     */
    public abstract void bindTextures(int first, IntBuffer targets, IntBuffer textures);

    /**
     * Binds the specified texture ids to sequential texture units and invalidates the GLStateManager.
     *
     * @param first    The first unit to bind to
     * @param targets  The texture targets
     * @param textures The textures to bind
     * @since 3.6.0
     */
    public abstract void bindTextures(int first, int[] targets, int[] textures);

    /**
     * Binds the specified sampler ids to sequential texture units and invalidates the GLStateManager.
     *
     * @param first    The first unit to bind to
     * @param samplers The samplers to bind
     */
    public abstract void bindSamplers(int first, IntBuffer samplers);

    /**
     * Binds the specified sampler ids to sequential texture units and invalidates the GLStateManager.
     *
     * @param first    The first unit to bind to
     * @param samplers The samplers to bind
     */
    public abstract void bindSamplers(int first, int... samplers);

    /**
     * @return The best implementation of multi-bind for this platform
     */
    public static VeilMultiBind get() {
        if (multiBind == null) {
            GLCapabilities caps = GL.getCapabilities();
            // TODO for some reason multi-bind doesn't work on some intel machines
            // It's not *that* big of a performance boost, so just disable on Intel
            if (VeilRenderSystem.gpuVendor() != GpuVendor.INTEL && (caps.OpenGL44 || caps.GL_ARB_multi_bind)) {
                multiBind = SUPPORTED;
                Veil.LOGGER.info("Multi-Bind supported, using core");
            } else {
                multiBind = LEGACY;
                Veil.LOGGER.info("Multi-Bind unsupported, using legacy");
            }
        }
        return multiBind;
    }

}
