package foundry.veil.mixin.pipeline.client;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import java.util.*;
@Mixin(DebugScreenOverlay.class)
public abstract class PipelineDebugScreenOverlayMixin {
    @WrapOperation(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/components/DebugScreenOverlay;extractLines(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;Z)V"))
    private void veil$debugLines(DebugScreenOverlay overlay,GuiGraphicsExtractor graphics,List<String> lines,boolean left,Operation<Void> original){
        if(!left){lines=new ArrayList<>(lines);VeilRenderSystem.renderer().addDebugInfo(lines::add);}original.call(overlay,graphics,lines,left);
    }
}
