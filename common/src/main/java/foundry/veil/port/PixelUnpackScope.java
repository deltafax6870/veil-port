package foundry.veil.port;

import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL15C.glBindBuffer;
import static org.lwjgl.opengl.GL21C.*;

/** Isolates CPU image uploads from the game's pixel-buffer and row-layout state. */
public final class PixelUnpackScope implements AutoCloseable {
    private static final int[] PARAMETERS = { GL_UNPACK_ALIGNMENT, GL_UNPACK_ROW_LENGTH,
            GL_UNPACK_IMAGE_HEIGHT, GL_UNPACK_SKIP_PIXELS, GL_UNPACK_SKIP_ROWS, GL_UNPACK_SKIP_IMAGES };
    private final int[] previous = new int[PARAMETERS.length];
    private final int buffer;
    private boolean closed;

    private PixelUnpackScope() {
        buffer = glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        for (int i=0;i<PARAMETERS.length;i++) previous[i] = glGetInteger(PARAMETERS[i]);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
        for (int i=0;i<PARAMETERS.length;i++) glPixelStorei(PARAMETERS[i], i==0 ? 1 : 0);
    }

    public static PixelUnpackScope open() { return new PixelUnpackScope(); }

    @Override public void close() {
        if (closed) return;
        closed = true;
        for (int i=0;i<PARAMETERS.length;i++) glPixelStorei(PARAMETERS[i], previous[i]);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, buffer);
    }
}
