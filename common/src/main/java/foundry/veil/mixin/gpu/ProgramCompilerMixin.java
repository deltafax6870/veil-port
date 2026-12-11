package foundry.veil.mixin.gpu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderSource;
import foundry.veil.port.NativePipelinePrograms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="com.mojang.blaze3d.opengl.GlDevice",remap=false)
public abstract class ProgramCompilerMixin {
    @ModifyVariable(method={"getOrCompilePipeline","precompilePipeline"},at=@At("HEAD"),argsOnly=true)
    private RenderPipeline veil$variant(RenderPipeline pipeline){return NativePipelinePrograms.effective(pipeline);}
    @WrapMethod(method="compileProgram")
    private GlProgram veil$compile(RenderPipeline pipeline,ShaderSource source,Operation<GlProgram> original){return NativePipelinePrograms.compile(pipeline,source,resolved->original.call(pipeline,resolved));}
    @Inject(method="clearPipelineCache",at=@At("TAIL"))
    private void veil$clearVariants(CallbackInfo ci){NativePipelinePrograms.cleared();}
}
