package foundry.veil.forge.mixin.client.perspective.sodium;

import foundry.veil.forge.ext.SodiumWorldRendererExtension;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.DeferredTaskList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.ArrayDeque;
import java.util.Map;

@Mixin(SodiumWorldRenderer.class)
public class SodiumWorldRendererMixin implements SodiumWorldRendererExtension {

    @Shadow(remap = false) private RenderSectionManager renderSectionManager;
    @Shadow(remap = false) private net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager uniformBufferManager;
    @Override public foundry.veil.forge.compat.sodium.SodiumViewState veil$captureView(){
        var manager=(RenderSectionManagerAccessor)renderSectionManager;var uniforms=(foundry.veil.forge.ext.SodiumUniformView)uniformBufferManager;
        return new foundry.veil.forge.compat.sodium.SodiumViewState(renderSectionManager.getRenderLists(),manager.veil$getRenderTree(),uniforms.veil$uniformData(),uniforms.veil$updated(),uniforms.veil$matrices(),uniforms.veil$fog());
    }
    @Override public void veil$restoreView(foundry.veil.forge.compat.sodium.SodiumViewState state){
        var manager=(RenderSectionManagerAccessor)renderSectionManager;
        if(state==null){manager.setRenderLists(SortedRenderLists.empty());manager.veil$setRenderTree(null);uniformBufferManager.prepareFrame();return;}
        manager.setRenderLists(state.lists());manager.veil$setRenderTree(state.tree());
        ((foundry.veil.forge.ext.SodiumUniformView)uniformBufferManager).veil$restore(state.uniforms(),state.updated(),state.matrices(),state.fog());
    }

    @Override
    public SortedRenderLists veil$getSortedRenderLists() {
        return this.renderSectionManager.getRenderLists();
    }

    @Override
    public DeferredTaskList veil$getTaskLists() {
        return ((RenderSectionManagerAccessor) this.renderSectionManager).getTaskLists();
    }

    @Override
    public void veil$setSortedRenderLists(SortedRenderLists sortedRenderLists) {
        ((RenderSectionManagerAccessor) this.renderSectionManager).setRenderLists(sortedRenderLists);
    }

    @Override
    public void veil$setTaskLists(DeferredTaskList taskLists) {
        ((RenderSectionManagerAccessor) this.renderSectionManager).setTaskLists(taskLists);
    }
}