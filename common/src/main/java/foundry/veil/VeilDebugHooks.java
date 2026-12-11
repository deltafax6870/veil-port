package foundry.veil;

/**
 * <p>Class designed to expose useful debugging functions buried in Minecraft source code.</p>
 * <p>The intent is to allow for an easy target for mixin or placing a breakpoint.</p>
 *
 * @author Ocelot
 */
public final class VeilDebugHooks {

    private static final java.util.concurrent.atomic.AtomicLong GL_ERRORS=new java.util.concurrent.atomic.AtomicLong();

    public static long errorCount(){return GL_ERRORS.get();}

    private VeilDebugHooks() {
    }

    public static void onGLError(int source, int type, int id, int severity, String message, long userParam) {
        if(type==org.lwjgl.opengl.GL43C.GL_DEBUG_TYPE_ERROR)GL_ERRORS.incrementAndGet();
    }
}
