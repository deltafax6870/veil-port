package foundry.veil.api.client.render.rendertype;

import foundry.veil.api.client.render.rendertype.VeilRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Extended render type builder that adds support for custom layers.
 */
public interface VeilRenderTypeBuilder {

    VeilRenderTypeBuilder textureState(VeilRenderState.EmptyTextureStateShard state);

    VeilRenderTypeBuilder shaderState(VeilRenderState.ShaderStateShard state);

    VeilRenderTypeBuilder transparencyState(VeilRenderState.TransparencyStateShard state);

    VeilRenderTypeBuilder depthTestState(VeilRenderState.DepthTestStateShard state);

    VeilRenderTypeBuilder cullState(VeilRenderState.CullStateShard state);

    VeilRenderTypeBuilder lightmapState(VeilRenderState.LightmapStateShard state);

    VeilRenderTypeBuilder overlayState(VeilRenderState.OverlayStateShard state);

    VeilRenderTypeBuilder layeringState(VeilRenderState.LayeringStateShard state);

    VeilRenderTypeBuilder outputState(VeilRenderState.OutputStateShard state);

    VeilRenderTypeBuilder texturingState(VeilRenderState.TexturingStateShard state);

    VeilRenderTypeBuilder writeMaskState(VeilRenderState.WriteMaskStateShard state);

    VeilRenderTypeBuilder lineState(VeilRenderState.LineStateShard state);

    VeilRenderTypeBuilder colorLogicState(VeilRenderState.ColorLogicStateShard state);

    VeilRenderTypeBuilder addLayer(VeilRenderState shard);

    default foundry.veil.api.client.render.rendertype.VeilCompositeState create(boolean affectsOutline) {
        return this.create(affectsOutline ? net.minecraft.client.renderer.rendertype.RenderSetup.OutlineProperty.AFFECTS_OUTLINE : net.minecraft.client.renderer.rendertype.RenderSetup.OutlineProperty.NONE);
    }

    foundry.veil.api.client.render.rendertype.VeilCompositeState create(net.minecraft.client.renderer.rendertype.RenderSetup.OutlineProperty outlineProperty);
}
