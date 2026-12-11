package foundry.veil.mixin.gpu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.port.BorrowedGlProgram;
import foundry.veil.port.NativeDrawContext;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(targets="com.mojang.blaze3d.opengl.GlCommandEncoder",remap=false)
public abstract class BorrowedProgramDrawMixin {
    @WrapMethod(method="drawFromBuffers")
    private void veil$externalDraw(GlRenderPass pass,int base,int first,int count,VertexFormat.IndexType index,GlRenderPipeline pipeline,int instances,Operation<Void> original){
        var context=new NativeDrawContext(pass);
        try(var states=foundry.veil.port.NativeDrawStates.open(context)) {
            if(pipeline.program() instanceof BorrowedGlProgram program){try(var scope=program.open(context)){original.call(pass,base,first,count,index,pipeline,instances);}}
            else original.call(pass,base,first,count,index,pipeline,instances);
        }
    }
}
