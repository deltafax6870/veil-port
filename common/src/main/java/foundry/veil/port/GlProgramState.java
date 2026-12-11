package foundry.veil.port;

/** Implemented on the native GL encoder to invalidate state changed by external programs. */
public interface GlProgramState {
    void veil$invalidateProgram();
}
