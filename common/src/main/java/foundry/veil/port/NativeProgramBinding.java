package foundry.veil.port;

import foundry.veil.api.client.render.shader.program.ProgramHandle;

/** Rendering lifecycle supplied by the actual owner of a linked external GL program. */
public interface NativeProgramBinding extends ProgramHandle {
    boolean alive();
    Scope open(NativeDrawContext context);
    void released();
    interface Scope extends AutoCloseable {@Override void close();}
}
