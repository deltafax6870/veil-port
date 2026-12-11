package foundry.veil.port;
import java.util.List;
/** Per-pass writebacks for rendered renderbuffer/array-layer references. */
public interface ReferencePassWrites { void veil$referenceWrites(List<ReferenceTexture> writes); }
