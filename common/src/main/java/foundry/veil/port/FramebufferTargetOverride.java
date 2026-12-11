package foundry.veil.port;
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.jetbrains.annotations.Nullable;
/** A temporary native attachment view; original target storage remains independently owned. */
public interface FramebufferTargetOverride {
    void veil$targetOverride(@Nullable RenderTarget target);
    @Nullable RenderTarget veil$targetOverride();
}
