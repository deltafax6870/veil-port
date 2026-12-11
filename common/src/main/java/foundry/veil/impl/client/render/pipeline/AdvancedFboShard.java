package foundry.veil.impl.client.render.pipeline;

import foundry.veil.Veil;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.client.render.framebuffer.FramebufferStack;
import foundry.veil.api.client.render.rendertype.VeilRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

@ApiStatus.Internal
public class AdvancedFboShard extends VeilRenderState.OutputStateShard {

    private final String fboName;

    public AdvancedFboShard(@Nullable Identifier fboName, Supplier<AdvancedFbo> fbo) {
        super(Veil.MODID+":advanced_fbo",new net.minecraft.client.renderer.rendertype.OutputTarget("veil_framebuffer",()->{
            AdvancedFbo value=fbo.get();return value==null?null:value.toRenderTarget();
        }));
        this.fboName = fboName != null ? fboName.toString() : "custom";
    }

    @Override
    public String toString() {
        return this.name + "[" + this.fboName + "]";
    }
}
