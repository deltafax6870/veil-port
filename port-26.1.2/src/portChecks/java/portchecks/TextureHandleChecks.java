package portchecks;

import foundry.veil.port.GlTextureHandle;
import static org.lwjgl.opengl.GL11C.*;

public final class TextureHandleChecks {
    private static int checks;
    private static void check(boolean value, String message) { checks++; if(!value) throw new AssertionError(message); }
    public static int run() {
        var handle = new GlTextureHandle();
        handle.free(); handle.free();
        int previous = glGetInteger(GL_TEXTURE_BINDING_2D);
        int first = handle.id();
        check(glIsTexture(first) && glGetInteger(GL_TEXTURE_BINDING_2D)==previous,
                "Lazy IDs must materialize a DSA-ready object without changing the caller's binding");
        check(first!=0 && handle.id()==first,"A lazily allocated texture must have one stable owner");
        handle.bind();
        check(glIsTexture(first) && glGetInteger(GL_TEXTURE_BINDING_2D)==first,"Binding must materialize and select the actual GL texture");
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,3,5,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
        check(glGetTexLevelParameteri(GL_TEXTURE_2D,0,GL_TEXTURE_WIDTH)==3,"Owned handles must retain actual texture storage");
        var offThreadFailure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
        Thread worker = new Thread(() -> { try { handle.free(); } catch(Throwable failure) { offThreadFailure.set(failure); } });
        worker.start();
        try {worker.join(3000);} catch(InterruptedException failure){Thread.currentThread().interrupt();throw new AssertionError(failure);}
        check(!worker.isAlive() && offThreadFailure.get() instanceof IllegalStateException,"Foreign threads must not destroy render-thread texture owners");
        check(glIsTexture(first),"Rejected foreign-thread destruction must preserve the texture");
        handle.free();
        check(!glIsTexture(first),"Freeing the owner must delete its texture");
        handle.free();
        handle.bind();
        int second = handle.id();
        check(glIsTexture(second),"Recreating a released resource must allocate a live texture");
        handle.free();
        check(!glIsTexture(second),"Recreated textures must still have exactly one owner");
        int transientId;
        try (var transientHandle = new GlTextureHandle()) {
            transientHandle.bind(); transientId=transientHandle.id();
        }
        check(!glIsTexture(transientId),"Closing a native resource scope must release its texture");
        check(glGetError()==GL_NO_ERROR,"Texture ownership checks must leave no GL errors");
        return checks;
    }
}
