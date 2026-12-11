package foundry.veil.forge.mixin.client.perspective.sodium;

import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import foundry.veil.forge.mixinhelper.PerspectiveChunkCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.storage.SectionStorage;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.*;
import net.caffeinemc.mods.sodium.client.render.chunk.occlusion.SectionTree;
import net.caffeinemc.mods.sodium.client.render.chunk.tree.RemovableMultiForest;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=RenderSectionManager.class,remap=false)
public abstract class RenderSectionManagerMixin {
    @Shadow @Final private SectionStorage renderSections;
    @Shadow @Final public RenderRegionManager regions;
    @Shadow @Final private ClientLevel level;
    @Shadow @Final private RemovableMultiForest renderableSectionTree;
    @Shadow private SortedRenderLists renderLists;
    @Shadow private DeferredTaskList taskLists;
    @Shadow private SectionTree renderTree;
    @Shadow protected abstract float getSearchDistance(FogParameters fog);
    @Inject(method="prepareRenderTrees",at=@At("HEAD"),cancellable=true)
    private void veil$keepMainCullTask(Camera camera,Viewport viewport,FogParameters fog,boolean immediate,CallbackInfo ci){if(VeilLevelPerspectiveRenderer.isRenderingPerspective())ci.cancel();}
    @Inject(method="finalizeRenderLists",at=@At("HEAD"),cancellable=true)
    private void veil$collectPerspective(Camera camera,Viewport viewport,FogParameters fog,boolean immediate,CallbackInfo ci){
        if(!VeilLevelPerspectiveRenderer.isRenderingPerspective())return;
        float distance=getSearchDistance(fog);
        var visitor=new PerspectiveChunkCollector(viewport,distance,-VeilLevelPerspectiveRenderer.getID(),renderSections,regions,level);
        renderableSectionTree.prepareForTraversal();renderableSectionTree.traverse(visitor,viewport,distance);
        renderLists=visitor.createRenderLists(viewport);taskLists=visitor.getPendingTaskLists();visitor.prepareForTraversal();renderTree=visitor;ci.cancel();
    }
}
