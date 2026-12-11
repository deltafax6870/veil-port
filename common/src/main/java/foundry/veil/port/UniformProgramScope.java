package foundry.veil.port;

import static org.lwjgl.opengl.GL11C.glGetInteger;
import static org.lwjgl.opengl.GL20C.GL_CURRENT_PROGRAM;
import static org.lwjgl.opengl.GL20C.glUseProgram;

/** Restores the actual program after legacy uniform uploads without relying on a removed game cache. */
public final class UniformProgramScope {
    private UniformProgramScope() {}
    public static void upload(int program, Runnable upload) {
        int previous = glGetInteger(GL_CURRENT_PROGRAM);
        if (program != previous) glUseProgram(program);
        try { upload.run(); }
        finally { if (program != previous) glUseProgram(previous); }
    }
}
