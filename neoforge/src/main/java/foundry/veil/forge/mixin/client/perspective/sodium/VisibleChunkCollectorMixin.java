package foundry.veil.forge.mixin.client.perspective.sodium;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import foundry.veil.forge.ext.RenderRegionExtension;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.VisibleChunkCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=VisibleChunkCollector.class,remap=false)
public abstract class VisibleChunkCollectorMixin {
    @WrapOperation(method="visit",at=@At(value="INVOKE",target="Lnet/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion;getRenderList()Lnet/caffeinemc/mods/sodium/client/render/chunk/lists/ChunkRenderList;"))
    private ChunkRenderList veil$separateLists(RenderRegion region,Operation<ChunkRenderList> original){return VeilLevelPerspectiveRenderer.isRenderingPerspective()?((RenderRegionExtension)region).veil$getPerspectiveRenderList():original.call(region);}
}
