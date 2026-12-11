package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.system.NativeResource;
import static org.lwjgl.opengl.GL11C.*;

/** Owns a raw GL texture used by Veil's extended-format framebuffer API. */
public final class GlTextureHandle implements NativeResource {
    private int id = -1;
    private final int target;
    private final int binding;
    public GlTextureHandle() { this(GL_TEXTURE_2D); }
    public GlTextureHandle(int target) {
        this.target = target;
        this.binding = switch(target) {
            case GL_TEXTURE_2D -> GL_TEXTURE_BINDING_2D;
            case org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP -> org.lwjgl.opengl.GL13C.GL_TEXTURE_BINDING_CUBE_MAP;
            case org.lwjgl.opengl.GL30C.GL_TEXTURE_2D_ARRAY -> org.lwjgl.opengl.GL30C.GL_TEXTURE_BINDING_2D_ARRAY;
            default -> throw new IllegalArgumentException("Unsupported texture target: " + target);
        };
    }
    public boolean allocated() { return id != -1; }
    private void bindId(int value) {
        if (target == GL_TEXTURE_2D) GlStateManager._bindTexture(value);
        else glBindTexture(target, value);
    }

    public int id() {
        RenderSystem.assertOnRenderThread();
        if (id == -1) {
            int previous = glGetInteger(binding);
            int created = GlStateManager._genTexture();
            if (created == 0) throw new IllegalStateException("Could not allocate a GL texture");
            try {
                // glGenTextures reserves a name; DSA users require an initialized object.
                bindId(created);
                id = created;
            } finally {
                bindId(previous);
            }
        }
        return id;
    }

    public void bind() { bindId(id()); }

    @Override
    public void free() {
        RenderSystem.assertOnRenderThread();
        if (id != -1) {
            GlStateManager._deleteTexture(id);
            id = -1;
        }
    }
}
