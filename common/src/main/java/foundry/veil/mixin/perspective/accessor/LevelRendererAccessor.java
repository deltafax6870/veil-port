package foundry.veil.mixin.perspective.accessor;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
    @Accessor("levelRenderState") LevelRenderState veil$getLevelState();
    @Mutable @Accessor("levelRenderState") void veil$setLevelState(LevelRenderState state);
    @Accessor("visibleSections") ObjectArrayList<SectionRenderDispatcher.RenderSection> veil$getVisibleSections();
    @Mutable @Accessor("visibleSections") void veil$setVisibleSections(ObjectArrayList<SectionRenderDispatcher.RenderSection> sections);
}
