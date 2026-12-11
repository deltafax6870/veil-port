package foundry.veil.api.client.render.rendertype;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.Veil;
import foundry.veil.api.client.render.VeilRenderBridge;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.vertex.VeilVertexFormat;
import foundry.veil.api.event.VeilRegisterFixedBuffersEvent;
import foundry.veil.impl.client.render.pipeline.CullFaceShard;
import foundry.veil.impl.client.render.rendertype.WhiteTextureStateShard;
import net.minecraft.util.Util;
import foundry.veil.api.client.render.rendertype.VeilRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.lwjgl.opengl.GL11C.*;
import static net.minecraft.client.renderer.rendertype.RenderType.*;
import static foundry.veil.api.client.render.rendertype.VeilRenderState.*;
import foundry.veil.api.client.render.rendertype.VeilCompositeState;

/**
 * Custom Veil-implemented render types.
 */
public final class VeilRenderType {

    public static final VeilRenderState.DepthTestStateShard NEVER_DEPTH_TEST = new VeilRenderState.DepthTestStateShard("never", GL_NEVER);
    public static final VeilRenderState.DepthTestStateShard LESS_DEPTH_TEST = new VeilRenderState.DepthTestStateShard("<", GL_LESS);
    public static final VeilRenderState.DepthTestStateShard NOTEQUAL_DEPTH_TEST = new VeilRenderState.DepthTestStateShard("<", GL_NOTEQUAL);
    public static final VeilRenderState.DepthTestStateShard GEQUAL_DEPTH_TEST = new VeilRenderState.DepthTestStateShard(">=", GL_GEQUAL);

    public static final VeilRenderState CULL_FRONT = new CullFaceShard(GL_FRONT);
    public static final VeilRenderState CULL_BACK = new CullFaceShard(GL_BACK);
    public static final VeilRenderState CULL_FRONT_AND_BACK = new CullFaceShard(GL_FRONT_AND_BACK);
    public static final VeilRenderState.WriteMaskStateShard NO_WRITE = new VeilRenderState.WriteMaskStateShard(false, false);
    public static final VeilRenderState.EmptyTextureStateShard WHITE_TEXTURE = new WhiteTextureStateShard();

    private static final EnumMap<foundry.veil.api.client.render.rendertype.ColorLogicOp, ColorLogicStateShard> COLOR_LOGIC_SHARDS = new EnumMap<>(foundry.veil.api.client.render.rendertype.ColorLogicOp.class);

    static {
        for (foundry.veil.api.client.render.rendertype.ColorLogicOp logicOp : foundry.veil.api.client.render.rendertype.ColorLogicOp.values()) {
            COLOR_LOGIC_SHARDS.put(logicOp, new ColorLogicStateShard(logicOp.name().toLowerCase(Locale.ROOT), () -> {
                org.lwjgl.opengl.GL11C.glEnable(GL_COLOR_LOGIC_OP);
                org.lwjgl.opengl.GL11C.glLogicOp(logicOp.value);
            }, ()->org.lwjgl.opengl.GL11C.glDisable(GL_COLOR_LOGIC_OP)));
        }
    }

    private static final ShaderStateShard PARTICLE = VeilRenderBridge.shaderState(Veil.veilPath("quasar/particle"));

    private static final BiFunction<Identifier, Boolean, RenderType> QUASAR_PARTICLE = Util.memoize((texture, additive) -> {
        VeilCompositeState state = VeilCompositeState.builder()
                .setShaderState(PARTICLE)
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTransparencyState(additive ? ADDITIVE_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                .setLightmapState(LIGHTMAP)
                .setWriteMaskState(COLOR_DEPTH_WRITE)
                .createCompositeState(false);
        return create(Veil.MODID + ":quasar_particle", VeilVertexFormat.QUASAR_PARTICLE, VertexFormat.Mode.QUADS, SMALL_BUFFER_SIZE, false, true, state);
    });
    private static final BiFunction<Identifier, Boolean, RenderType> QUASAR_TRAIL = Util.memoize((texture, additive) -> {
        VeilCompositeState state = VeilCompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTransparencyState(additive ? ADDITIVE_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                .setWriteMaskState(COLOR_DEPTH_WRITE)
                .setCullState(NO_CULL)
                .createCompositeState(false);
        return create(Veil.MODID + ":quasar_trail", DefaultVertexFormat.ENTITY, VertexFormat.Mode.TRIANGLE_STRIP, TRANSIENT_BUFFER_SIZE, false, false, state);
    });
    private static final Function<Boolean, RenderType> NO_TEXTURE_QUASAR_TRAIL = Util.memoize((additive) -> {
        VeilCompositeState state = VeilCompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                .setTextureState(WHITE_TEXTURE)
                .setTransparencyState(additive ? ADDITIVE_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                .setWriteMaskState(COLOR_DEPTH_WRITE)
                .setCullState(NO_CULL)
                .createCompositeState(false);
        return create(Veil.MODID + ":quasar_trail", DefaultVertexFormat.ENTITY, VertexFormat.Mode.TRIANGLE_STRIP, TRANSIENT_BUFFER_SIZE, false, false, state);
    }) ;

    private static final class DebugLine {private static final RenderType TYPE=RenderType.create("veil_debug_line_strip",
        net.minecraft.client.renderer.rendertype.RenderSetup.builder(net.minecraft.client.renderer.RenderPipelines.DEBUG_FILLED_BOX.toBuilder()
            .withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil","debug_line_strip")).withVertexFormat(DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.DEBUG_LINE_STRIP).build()).createRenderSetup());}
    public static RenderType debugLineStrip(){return DebugLine.TYPE;}

    public static RenderType quasarParticle(Identifier texture, boolean additive) {
        return QUASAR_PARTICLE.apply(texture, additive);
    }

    public static RenderType quasarTrail(@Nullable Identifier texture) {
        return quasarTrail(texture, true);
    }

    public static RenderType quasarTrail(@Nullable Identifier texture, boolean additive) {
        return texture != null ? QUASAR_TRAIL.apply(texture, additive) : NO_TEXTURE_QUASAR_TRAIL.apply(additive);
    }

    public static TransparencyStateShard noTransparencyShard() {
        return VeilRenderState.NO_TRANSPARENCY;
    }

    public static TransparencyStateShard additiveTransparencyShard() {
        return VeilRenderState.ADDITIVE_TRANSPARENCY;
    }

    public static TransparencyStateShard lightningTransparencyShard() {
        return VeilRenderState.LIGHTNING_TRANSPARENCY;
    }

    public static TransparencyStateShard glintTransparencyShard() {
        return VeilRenderState.GLINT_TRANSPARENCY;
    }

    public static TransparencyStateShard crumblingTransparencyShard() {
        return VeilRenderState.CRUMBLING_TRANSPARENCY;
    }

    public static TransparencyStateShard translucentTransparencyShard() {
        return VeilRenderState.TRANSLUCENT_TRANSPARENCY;
    }

    public static DepthTestStateShard noDepthTestShard() {
        return VeilRenderState.NO_DEPTH_TEST;
    }

    public static DepthTestStateShard equalDepthTestShard() {
        return VeilRenderState.EQUAL_DEPTH_TEST;
    }

    public static DepthTestStateShard lequalDepthTestShard() {
        return VeilRenderState.LEQUAL_DEPTH_TEST;
    }

    public static DepthTestStateShard greaterDepthTestShard() {
        return VeilRenderState.GREATER_DEPTH_TEST;
    }

    public static CullStateShard cullShard() {
        return VeilRenderState.CULL;
    }

    public static CullStateShard noCullShard() {
        return VeilRenderState.NO_CULL;
    }

    public static LightmapStateShard lightmap() {
        return VeilRenderState.LIGHTMAP;
    }

    public static LightmapStateShard noLightmap() {
        return VeilRenderState.NO_LIGHTMAP;
    }

    public static OverlayStateShard overlay() {
        return VeilRenderState.OVERLAY;
    }

    public static OverlayStateShard noOverlay() {
        return VeilRenderState.NO_OVERLAY;
    }

    public static LayeringStateShard noLayering() {
        return VeilRenderState.NO_LAYERING;
    }

    public static LayeringStateShard polygonOffsetLayering() {
        return VeilRenderState.POLYGON_OFFSET_LAYERING;
    }

    public static LayeringStateShard viewOffsetLayering() {
        return VeilRenderState.VIEW_OFFSET_Z_LAYERING;
    }

    public static WriteMaskStateShard colorDepthWriteShard() {
        return VeilRenderState.COLOR_DEPTH_WRITE;
    }

    public static WriteMaskStateShard colorWriteShard() {
        return VeilRenderState.COLOR_WRITE;
    }

    public static WriteMaskStateShard depthWriteShard() {
        return VeilRenderState.DEPTH_WRITE;
    }

    public static ColorLogicStateShard colorLogicStateShard(foundry.veil.api.client.render.rendertype.ColorLogicOp op) {
        return COLOR_LOGIC_SHARDS.get(op);
    }

    /**
     * Retrieves and caches a render type with the specified id.
     *
     * @param id     The id of the render type to get
     * @param params Additional parameters to configure the render type
     * @return The render type created or <code>null</code> if unregistered or an error occurs
     */
    @Contract(pure = true)
    public static @Nullable RenderType get(Identifier id, Object... params) {
        return VeilRenderSystem.renderer().getDynamicRenderTypeManager().get(id, params);
    }

    /**
     * Creates a new wrapper pointing to a.
     *
     * @param id The id of the render type to wrap
     * @return A wrapper render type that points to the specified dynamic render type
     * @since 2.0.0
     */
    @Contract(value = "_->new", pure = true)
    public static RenderTypeWrapper getWrapper(Identifier id) {
        return new RenderTypeWrapper(id);
    }

    /**
     * Retrieves the name of the specified render shard.
     *
     * @param shard The render shard to get the name of
     * @return The name of the render type to get
     */
    @Contract(pure = true)
    public static String getName(VeilRenderState shard) {
        return shard.getName();
    }

    public static String getName(RenderType type){return ((foundry.veil.mixin.gpu.accessor.RenderTypeSetupAccessor)type).veil$getName();}
    public static VeilRenderTypeAccessor getShards(RenderType renderType){
        if(renderType instanceof ComposedRenderType composed)return composed.state;
        throw new IllegalArgumentException("Render type has no Veil composition: "+renderType);
    }
    public static RenderType create(String name,VertexFormat format,VertexFormat.Mode mode,int size,boolean crumbling,boolean sort,VeilCompositeState state){
        var type=new ComposedRenderType(name,state.nativeSetup(name,format,mode,size,crumbling,sort),state);
        foundry.veil.api.client.registry.RenderTypeShardRegistry.inject(type);return type;
    }
    public static final class ComposedRenderType extends RenderType {
        private final String label;private final VeilCompositeState state;
        public ComposedRenderType(String name,net.minecraft.client.renderer.rendertype.RenderSetup setup,VeilCompositeState state){super(name,setup);this.label=name;this.state=state;}
        public VeilCompositeState state(){return state;}
    }

    /**
     * Creates a render type that uses a single draw buffer, but re-uses the data to draw the specified layers.
     *
     * @param layers The layers to use
     * @return A render type that draws all layers from a single buffer
     * @throws IllegalStateException If there are zero layers, the vertex formats don't all match, or the primitive modes don't match
     */
    @Contract(pure = true)
    public static RenderType layered(RenderType... layers) {
        if (layers.length == 0) {
            throw new IllegalArgumentException("At least 1 render type must be specified");
        }
        if (layers.length == 1) {
            return layers[0];
        }

        RenderType[] array = new RenderType[layers.length - 1];
        VertexFormat format = layers[0].format();
        VertexFormat.Mode mode = layers[0].mode();
        int bufferSize = layers[0].bufferSize();
        boolean sortOnUpload = layers[0].sortOnUpload();

        for (int i = 1; i < layers.length; i++) {
            RenderType layer = layers[i];
            if (!layer.format().equals(format)) {
                throw new IllegalArgumentException("Expected " + layer + " to use " + format + ", but was " + layer.format());
            }
            if (!layer.mode().equals(mode)) {
                throw new IllegalArgumentException("Expected " + layer + " to use " + mode + ", but was " + layer.mode());
            }
            bufferSize = Math.max(bufferSize, layer.bufferSize());
            if (layer.sortOnUpload()) {
                sortOnUpload = true;
            }
            array[i - 1] = layer;
        }
        return new LayeredRenderType(layers[0], array, "LayeredRenderType[" + Arrays.stream(layers).map(VeilRenderType::getName).collect(Collectors.joining(", ")) + "]", bufferSize, sortOnUpload);
    }

    /**
     * Layers multiple render types on top of each other to re-use the same mesh data when rendering.
     * <br>
     * Essentially, this acts as "render passes" for a render type.
     */
    public static class LayeredRenderType extends foundry.veil.port.NativeLayeredRenderType {

        private final RenderType[] layers;

        private LayeredRenderType(RenderType defaultValue, RenderType[] layers, String name, int bufferSize, boolean sortOnUpload) {
            super(defaultValue, layers, name, bufferSize, sortOnUpload);
            this.layers = layers;
        }

        /**
         * @return All additional render layers this render type should render
         */
        public RenderType[] getLayers() {
            return this.layers;
        }
    }

    /**
     * Wraps a Veil dynamic render type with a static render type. Useful for {@link net.neoforged.neoforge.client.event.RegisterNamedRenderTypesEvent} or {@link VeilRegisterFixedBuffersEvent}.
     *
     * @since 2.0.0
     */
    public static class RenderTypeWrapper extends RenderType implements foundry.veil.mixin.gpu.accessor.RenderTypeSetupAccessor {

        private static final net.minecraft.client.renderer.rendertype.RenderSetup FALLBACK_SETUP = net.minecraft.client.renderer.rendertype.RenderSetup
                .builder(net.minecraft.client.renderer.RenderPipelines.DEBUG_FILLED_BOX).bufferSize(TRANSIENT_BUFFER_SIZE).createRenderSetup();

        private static final Object[] NO_PARAMS = new Object[0];

        private final Identifier id;
        private Object[] params;

        private RenderTypeWrapper(Identifier id) {
            super(id.toString(), FALLBACK_SETUP);
            this.id = id;
            this.params = NO_PARAMS;
        }

        @Override public String veil$getName(){return name;}

        @Override
        public net.minecraft.client.renderer.rendertype.RenderSetup veil$getSetup() {
            RenderType type = this.get();
            return type == null ? FALLBACK_SETUP : ((foundry.veil.mixin.gpu.accessor.RenderTypeSetupAccessor) type).veil$getSetup();
        }

        @Override public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
            RenderType type = this.get(); return type == null ? super.pipeline() : type.pipeline();
        }
        @Override public net.minecraft.client.renderer.rendertype.OutputTarget outputTarget() {
            RenderType type = this.get(); return type == null ? super.outputTarget() : type.outputTarget();
        }
        @Override public boolean hasBlending() {
            RenderType type = this.get(); return type != null && type.hasBlending();
        }

        @Override
        public void draw(@NotNull MeshData meshData) {
            RenderType renderType = this.get();
            if (renderType != null) {
                renderType.draw(meshData);
            } else {
                meshData.close();
            }
        }

        @Override
        public int bufferSize() {
            RenderType renderType = this.get();
            return renderType != null ? renderType.bufferSize() : TRANSIENT_BUFFER_SIZE;
        }

        @Override
        public @NotNull VertexFormat format() {
            RenderType renderType = this.get();
            return renderType != null ? renderType.format() : super.format();
        }

        @Override
        public VertexFormat.@NotNull Mode mode() {
            RenderType renderType = this.get();
            return renderType != null ? renderType.mode() : super.mode();
        }

        @Override
        public @NotNull Optional<RenderType> outline() {
            RenderType renderType = this.get();
            return renderType != null ? renderType.outline() : Optional.empty();
        }

        @Override
        public boolean isOutline() {
            RenderType renderType = this.get();
            return renderType != null && renderType.isOutline();
        }

        @Override
        public boolean affectsCrumbling() {
            RenderType renderType = this.get();
            return renderType != null && renderType.affectsCrumbling();
        }

        @Override
        public boolean canConsolidateConsecutiveGeometry() {
            RenderType renderType = this.get();
            return renderType != null && renderType.canConsolidateConsecutiveGeometry();
        }

        @Override
        public boolean sortOnUpload() {
            RenderType renderType = this.get();
            return renderType != null && renderType.sortOnUpload();
        }

        /**
         * Sets the parameters to pass to the render type.
         *
         * @param params The new parameters
         */
        public void setParams(Object... params) {
            if (params.length == 0) {
                this.params = NO_PARAMS;
            } else if (this.params.length == params.length) {
                System.arraycopy(params, 0, this.params, 0, params.length);
            } else {
                this.params = Arrays.copyOf(params, params.length);
            }
        }

        /**
         * @return The dynamic render type instance or <code>null</code> if it failed to load
         */
        public @Nullable RenderType get() {
            return VeilRenderSystem.renderer().getDynamicRenderTypeManager().get(this.id, this.params);
        }
    }

    private VeilRenderType() {}
}
