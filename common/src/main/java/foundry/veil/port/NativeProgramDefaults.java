package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlRenderPass;
import foundry.veil.ext.ScalarProgramExtension;
import foundry.veil.mixin.gpu.accessor.GlRenderPassAccessor;

/** Applies compatibility defaults after the actual per-draw native buffer selection. */
public final class NativeProgramDefaults {
    private NativeProgramDefaults() { }
    public static void apply(GlRenderPass pass) {
        var access=(GlRenderPassAccessor)pass;
        if(!(access.veil$getPipeline().program() instanceof ScalarProgramExtension program) || !program.veil$hasDefaultScalars())return;
        boolean chunk=access.veil$getPipeline().info().getUniforms().stream().anyMatch(value->value.name().equals("ChunkSection"));
        NativeUniformState.withBindings(access.veil$getUniforms(),chunk,()->ProgramDefaultUniforms.apply(program::veil$getScalarUniform,
                ()->NativeUniformState.dynamic().modelView(),NativeUniformState::projection));
    }
}
