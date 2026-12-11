package foundry.veil.mixin.pipeline.client;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexSorting;
import foundry.veil.port.CustomChunkLayers;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.chunk.*;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import java.util.List;
@Mixin(SectionCompiler.class)
public abstract class CustomSectionCompilerMixin {
    @Unique private static final ThreadLocal<CustomChunkLayers.Build> VEIL_BUILD=new ThreadLocal<>();
    @WrapMethod(method="compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;")
    private SectionCompiler.Results veil$collect(SectionPos section,RenderSectionRegion region,VertexSorting sorting,SectionBufferBuilderPack buffers,List<net.neoforged.neoforge.client.event.AddSectionGeometryEvent.AdditionalSectionRenderer> extra,Operation<SectionCompiler.Results> original){
        var previous=VEIL_BUILD.get();try(var build=new CustomChunkLayers.Build()){
            VEIL_BUILD.set(build);var result=original.call(section,region,sorting,buffers,extra);build.finish(result);return result;
        }finally{if(previous==null)VEIL_BUILD.remove();else VEIL_BUILD.set(previous);}
    }
    @Inject(method={"lambda$compile$0","lambda$compile$1"},at=@At("HEAD"),cancellable=true,remap=false)
    private void veil$route(java.util.Map<?,?> started,SectionBufferBuilderPack buffers,float x,float y,float z,net.minecraft.client.resources.model.geometry.BakedQuad quad,com.mojang.blaze3d.vertex.QuadInstance instance,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        var build=VEIL_BUILD.get();if(build!=null && build.capture(x,y,z,quad,instance))ci.cancel();
    }
}
