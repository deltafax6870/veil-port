package foundry.veil.port;

import com.mojang.blaze3d.buffers.GpuBuffer;
import foundry.veil.mixin.gpu.accessor.GlBufferAccessor;

/** Accesses a live native GL buffer without creating a second resource owner. */
public final class NativeBufferHandles {
    private NativeBufferHandles() {}
    public static int id(GpuBuffer buffer) {
        if (buffer.isClosed()) throw new IllegalStateException("Cannot bind a closed GPU buffer");
        if (!(buffer instanceof GlBufferAccessor access)) throw new UnsupportedOperationException("Veil vertex arrays require an OpenGL buffer");
        return access.veil$getHandle();
    }
}
