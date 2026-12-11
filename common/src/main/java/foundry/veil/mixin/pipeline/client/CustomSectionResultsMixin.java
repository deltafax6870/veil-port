package foundry.veil.mixin.pipeline.client;
import foundry.veil.port.CustomChunkLayers;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.*;
@Mixin(SectionCompiler.Results.class)
public abstract class CustomSectionResultsMixin implements CustomChunkLayers.Results {
    @Unique private Map<RenderType,CustomChunkLayers.Mesh> veil$meshes=Map.of();
    @Override public Map<RenderType,CustomChunkLayers.Mesh> veil$takeCustomMeshes(){var result=veil$meshes;veil$meshes=Map.of();return result;}
    @Override public void veil$customMeshes(Map<RenderType,CustomChunkLayers.Mesh> meshes){veil$meshes=meshes;}
    @Inject(method="release",at=@At("HEAD")) private void veil$release(CallbackInfo ci){veil$takeCustomMeshes().values().forEach(CustomChunkLayers.Mesh::close);}
}
