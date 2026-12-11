package foundry.veil.mixin.performance.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import foundry.veil.ext.PerformanceRenderTargetExtension;
import foundry.veil.port.NativeRenderTargets;
import org.spongepowered.asm.mixin.Mixin;

/** Native command encoders own texture copies, clears and presentation in this version. */
@Mixin(RenderTarget.class)
public abstract class PerformanceRenderTargetMixin implements PerformanceRenderTargetExtension {
    @Override
    public void veil$clearColorBuffer(boolean clearError) {
        NativeRenderTargets.clearColorOnly((RenderTarget) (Object) this);
        if (clearError) org.lwjgl.opengl.GL11C.glGetError();
    }
}
