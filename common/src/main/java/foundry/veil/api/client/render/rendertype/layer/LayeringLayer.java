package foundry.veil.api.client.render.rendertype.layer;

import com.mojang.serialization.MapCodec;
import foundry.veil.api.client.registry.RenderTypeLayerRegistry;
import foundry.veil.api.client.render.rendertype.VeilRenderType;
import foundry.veil.api.client.render.rendertype.VeilRenderTypeBuilder;
import foundry.veil.api.client.render.rendertype.VeilRenderState;

public record LayeringLayer(LayerTemplateValue<LayeringState> mode) implements RenderTypeLayer {

    public static final MapCodec<LayeringLayer> CODEC = LayerTemplateValue.enumCodec(LayeringState.class)
            .optionalFieldOf("mode", LayerTemplateValue.raw(LayeringState.POLYGON_OFFSET))
            .xmap(LayeringLayer::new, LayeringLayer::mode);

    @Override
    public void addShard(VeilRenderTypeBuilder builder, Object... params) {
        builder.layeringState(this.mode.parse(params).shard);
    }

    @Override
    public RenderTypeLayerRegistry.LayerType<?> getType() {
        return RenderTypeLayerRegistry.LAYERING.get();
    }

    public enum LayeringState {
        NONE(VeilRenderType.noLayering()),
        POLYGON_OFFSET(VeilRenderType.polygonOffsetLayering()),
        VIEW_OFFSET(VeilRenderType.viewOffsetLayering());

        private final VeilRenderState.LayeringStateShard shard;

        LayeringState(VeilRenderState.LayeringStateShard shard) {
            this.shard = shard;
        }

        public VeilRenderState.LayeringStateShard getShard() {
            return this.shard;
        }
    }
}
