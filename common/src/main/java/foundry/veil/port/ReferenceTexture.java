package foundry.veil.port;

/** Coherency for native texture commands targeting a framebuffer-owned reference surface. */
public interface ReferenceTexture {
    void beforeRead();
    void beforeWrite();
    void afterWrite();
}
