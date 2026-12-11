package foundry.veil.forge.mixin.client.perspective.sodium;

import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.DeferredTaskList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.ArrayDeque;
import java.util.Map;

@Mixin(RenderSectionManager.class)
public interface RenderSectionManagerAccessor {

    @Accessor("renderTree") net.caffeinemc.mods.sodium.client.render.chunk.occlusion.SectionTree veil$getRenderTree();
    @Accessor("renderTree") void veil$setRenderTree(net.caffeinemc.mods.sodium.client.render.chunk.occlusion.SectionTree tree);
    @Accessor(remap = false)
    DeferredTaskList getTaskLists();

    @Accessor(remap = false)
    void setRenderLists(SortedRenderLists renderLists);

    @Accessor(remap = false)
    void setTaskLists(DeferredTaskList taskLists);
}
