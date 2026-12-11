package foundry.veil.forge.ext;

import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.DeferredTaskList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;

import java.util.ArrayDeque;
import java.util.Map;

public interface SodiumWorldRendererExtension {

    foundry.veil.forge.compat.sodium.SodiumViewState veil$captureView();
    void veil$restoreView(foundry.veil.forge.compat.sodium.SodiumViewState state);
    SortedRenderLists veil$getSortedRenderLists();

    DeferredTaskList veil$getTaskLists();

    void veil$setSortedRenderLists(SortedRenderLists sortedRenderLists);

    void veil$setTaskLists(DeferredTaskList taskLists);
}
