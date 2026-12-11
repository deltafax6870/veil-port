package foundry.veil.mixin.pipeline.client;
import foundry.veil.port.CustomChunkLayers;
import net.minecraft.client.renderer.chunk.*;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.*;
@Mixin(CompiledSectionMesh.class)
public abstract class CustomCompiledSectionMixin implements CustomChunkLayers.Section {
    @Unique private Map<RenderType,CustomChunkLayers.Mesh> veil$meshes=Map.of();
    @Inject(method="<init>",at=@At("RETURN")) private void veil$adopt(TranslucencyPointOfView pov,SectionCompiler.Results results,CallbackInfo ci){veil$meshes=((CustomChunkLayers.Results)(Object)results).veil$takeCustomMeshes();}
    @Override public Map<RenderType,CustomChunkLayers.Mesh> veil$customMeshes(){return veil$meshes;}
    @Inject(method="hasRenderableLayers",at=@At("HEAD"),cancellable=true) private void veil$visible(CallbackInfoReturnable<Boolean> cir){if(!veil$meshes.isEmpty())cir.setReturnValue(true);}
    @Inject(method="close",at=@At("HEAD")) private void veil$release(CallbackInfo ci){veil$meshes.values().forEach(CustomChunkLayers.Mesh::close);veil$meshes=Map.of();}
}
