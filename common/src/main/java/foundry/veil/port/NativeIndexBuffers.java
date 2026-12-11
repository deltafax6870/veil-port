package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import static org.lwjgl.opengl.GL15C.GL_ELEMENT_ARRAY_BUFFER;

/** Binds the current native sequential index allocation, including after growth. */
public final class NativeIndexBuffers {
    private NativeIndexBuffers() {}
    public static VertexFormat.IndexType bind(RenderSystem.AutoStorageIndexBuffer indices, int count) {
        RenderSystem.assertOnRenderThread();
        if (count < 0) throw new IllegalArgumentException("Index count must be nonnegative");
        int id = count == 0 ? 0 : NativeBufferHandles.id(indices.getBuffer(count));
        GlStateManager._glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, id);
        return indices.type();
    }
}
