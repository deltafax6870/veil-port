package foundry.veil.mixin.gpu;

import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import foundry.veil.port.GlProgramState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "com.mojang.blaze3d.opengl.GlCommandEncoder", remap = false)
public abstract class GlCommandEncoderMixin implements GlProgramState {
    @Shadow private GlProgram lastProgram;
    @Shadow private RenderPipeline lastPipeline;

    @Override public void veil$invalidateProgram() {
        lastProgram = null;
        lastPipeline = null;
    }
    @org.spongepowered.asm.mixin.injection.Inject(method="trySetup",at=@org.spongepowered.asm.mixin.injection.At("RETURN"))
    private void veil$nativeSelection(com.mojang.blaze3d.opengl.GlRenderPass pass,java.util.Collection<String> dynamic,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if(cir.getReturnValue())foundry.veil.port.ExternalProgramSelection.clear();
    }
}
