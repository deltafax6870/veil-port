package foundry.veil.api.client.render.rendertype.layer;

import com.mojang.serialization.MapCodec;
import foundry.veil.api.client.registry.RenderTypeLayerRegistry;
import foundry.veil.api.client.render.rendertype.VeilRenderTypeBuilder;
import net.minecraft.client.Minecraft;
import foundry.veil.api.client.render.rendertype.VeilRenderState;

public record VanillaShaderLayer(LayerTemplateValue<String> shaderName) implements RenderTypeLayer {

    public static final MapCodec<VanillaShaderLayer> CODEC = LayerTemplateValue.STRING_CODEC
            .fieldOf("name")
            .xmap(VanillaShaderLayer::new, VanillaShaderLayer::shaderName);

    @Override
    public void addShard(VeilRenderTypeBuilder builder, Object... params) {
        String shaderId = this.shaderName.parse(params);
        builder.shaderState(new VeilRenderState.ShaderStateShard(() -> nativePipeline(shaderId)));
    }

    private static com.mojang.blaze3d.pipeline.RenderPipeline nativePipeline(String shader){
        var id=net.minecraft.resources.Identifier.parse(shader);
        return net.minecraft.client.renderer.RenderPipelines.getStaticPipelines().stream()
            .filter(pipeline->pipeline.getLocation().equals(id) || pipeline.getLocation().getPath().equals("pipeline/"+id.getPath()))
            .findFirst().orElseThrow(()->new IllegalArgumentException("Unknown native shader pipeline: "+shader));
    }

    @Override
    public RenderTypeLayerRegistry.LayerType<?> getType() {
        return RenderTypeLayerRegistry.VANILLA_SHADER.get();
    }
}
