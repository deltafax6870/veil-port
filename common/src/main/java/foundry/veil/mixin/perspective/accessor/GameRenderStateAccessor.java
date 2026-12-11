package foundry.veil.mixin.perspective.accessor;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(GameRenderState.class)
public interface GameRenderStateAccessor {
    @Mutable @Accessor("levelRenderState") void veil$setLevelState(LevelRenderState state);
}
