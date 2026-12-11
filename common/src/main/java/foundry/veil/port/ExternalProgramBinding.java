package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.mixin.gpu.accessor.GpuDeviceAccessor;

/** Binds Veil's GL programs without leaving the game's pipeline cache stale. */
public final class ExternalProgramBinding {
    private ExternalProgramBinding() {}

    public static void use(int program) {
        RenderSystem.assertOnRenderThread();
        var backend = ((GpuDeviceAccessor) RenderSystem.getDevice()).veil$getBackend();
        if (!(backend.createCommandEncoder() instanceof GlProgramState state)) {
            throw new UnsupportedOperationException("Veil programs require an OpenGL encoder");
        }
        GlStateManager._glUseProgram(program);
        state.veil$invalidateProgram();
    }
}
