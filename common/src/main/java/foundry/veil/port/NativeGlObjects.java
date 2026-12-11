package foundry.veil.port;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL;
/** Creates real storage owners before named-object operations are issued. */
public final class NativeGlObjects {
    private NativeGlObjects(){}
    public static int buffer(){
        RenderSystem.assertOnRenderThread();var caps=GL.getCapabilities();
        if(caps.OpenGL45 || caps.GL_ARB_direct_state_access)return org.lwjgl.opengl.ARBDirectStateAccess.glCreateBuffers();
        int id=org.lwjgl.opengl.GL15C.glGenBuffers();
        int previous=org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL31C.GL_COPY_WRITE_BUFFER);
        try{org.lwjgl.opengl.GL15C.glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_WRITE_BUFFER,id);}
        finally{org.lwjgl.opengl.GL15C.glBindBuffer(org.lwjgl.opengl.GL31C.GL_COPY_WRITE_BUFFER,previous);}
        return id;
    }
}
