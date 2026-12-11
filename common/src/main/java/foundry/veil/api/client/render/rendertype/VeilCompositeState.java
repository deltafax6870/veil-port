package foundry.veil.api.client.render.rendertype;

import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.ext.CompositeStateExtension;
import foundry.veil.impl.client.render.pipeline.ShaderProgramShard;
import foundry.veil.port.*;
import net.minecraft.client.renderer.rendertype.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import static foundry.veil.api.client.render.rendertype.VeilRenderState.*;

/** Declarative Veil state lowered to real RenderPipeline and RenderSetup resources. */
public final class VeilCompositeState implements VeilRenderTypeAccessor,CompositeStateExtension {
    private static final AtomicLong IDS=new AtomicLong();
    private final EmptyTextureStateShard texture;
    private final ShaderStateShard shader;
    private final TransparencyStateShard transparency;
    private final DepthTestStateShard depthTest;
    private final CullStateShard cull;
    private final LightmapStateShard lightmap;
    private final OverlayStateShard overlay;
    private final LayeringStateShard layering;
    private final OutputStateShard output;
    private final TexturingStateShard texturing;
    private final WriteMaskStateShard writeMask;
    private final LineStateShard line;
    private final ColorLogicStateShard colorLogic;
    private final RenderSetup.OutlineProperty outline;
    private final List<VeilRenderState> extras=new ArrayList<>();
    private VeilCompositeState(Builder builder,RenderSetup.OutlineProperty outline){
        this.texture=builder.texture;
        this.shader=builder.shader;
        this.transparency=builder.transparency;
        this.depthTest=builder.depthTest;
        this.cull=builder.cull;
        this.lightmap=builder.lightmap;
        this.overlay=builder.overlay;
        this.layering=builder.layering;
        this.output=builder.output;
        this.texturing=builder.texturing;
        this.writeMask=builder.writeMask;
        this.line=builder.line;
        this.colorLogic=builder.colorLogic;
        this.outline=outline;extras.addAll(builder.extras);
    }
    public static Builder builder(){return new Builder();}
    @Override public EmptyTextureStateShard textureState(){return texture;}
    @Override public ShaderStateShard shaderState(){return shader;}
    @Override public TransparencyStateShard transparencyState(){return transparency;}
    @Override public DepthTestStateShard depthTestState(){return depthTest;}
    @Override public CullStateShard cullState(){return cull;}
    @Override public LightmapStateShard lightmapState(){return lightmap;}
    @Override public OverlayStateShard overlayState(){return overlay;}
    @Override public LayeringStateShard layeringState(){return layering;}
    @Override public OutputStateShard outputState(){return output;}
    @Override public TexturingStateShard texturingState(){return texturing;}
    @Override public WriteMaskStateShard writeMaskState(){return writeMask;}
    @Override public LineStateShard lineState(){return line;}
    @Override public ColorLogicStateShard colorLogicState(){return colorLogic;}
    @Override public RenderSetup.OutlineProperty outlineProperty(){return outline;}
    @Override public List<VeilRenderState> states(){var result=new ArrayList<VeilRenderState>();
        result.addAll(List.of(texture,shader,transparency,depthTest,cull,lightmap,overlay,layering,output,texturing,writeMask,line,colorLogic));result.addAll(extras);return List.copyOf(result);
    }
    @Override public void veil$addShards(Collection<VeilRenderState> states){extras.addAll(states);}
    public RenderSetup nativeSetup(String name,VertexFormat format,VertexFormat.Mode mode,int size,boolean crumbling,boolean sort){
        var base=shader.pipeline();
        var pipelineBuilder=base.toBuilder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil","composed/"+IDS.incrementAndGet())).withVertexFormat(format,mode)
            .withCull(cull.cull).withColorTargetState(new ColorTargetState(transparency.blend,writeMask.color?ColorTargetState.WRITE_ALL:ColorTargetState.WRITE_NONE));
        pipelineBuilder.withDepthStencilState(depthTest.compare==com.mojang.blaze3d.platform.CompareOp.ALWAYS_PASS && !writeMask.depth?Optional.empty():
            Optional.of(new DepthStencilState(depthTest.compare,writeMask.depth,layering.polygonOffset?-1f:0,layering.polygonOffset?-10f:0)));
        for(var sampler:texture.samplers())if(!base.getSamplers().contains(sampler))pipelineBuilder.withSampler(sampler);
        if(lightmap.enabled && !base.getSamplers().contains("Sampler2"))pipelineBuilder.withSampler("Sampler2");
        if(overlay.enabled && !base.getSamplers().contains("Sampler1"))pipelineBuilder.withSampler("Sampler1");
        var pipeline=pipelineBuilder.build();
        if(shader instanceof ShaderProgramShard external){
            NativePipelinePrograms.register(pipeline,(actual,buffers)->{
                var program=VeilRenderSystem.renderer().getShaderManager().getShader(external.getShader());
                return program instanceof foundry.veil.impl.client.render.shader.program.ShaderProgramImpl impl?impl.nativeBinding(buffers):null;
            });
        }
        NativeDrawStates.register(pipeline,context->{
            var applied=new ArrayList<VeilRenderState>();
            var snapshot=new NativePipelineFlags();
            try {for(var state:states())if(state.immediate()){state.setupRenderState();applied.add(state);}}
            catch(Throwable failure){try{unwind(applied);}catch(Throwable cleanup){failure.addSuppressed(cleanup);}finally{snapshot.restore();}throw failure;}
            return ()->{try{unwind(applied);}finally{snapshot.restore();}};
        });
        var setup=RenderSetup.builder(pipeline).bufferSize(size).setOutline(outline).setOutputTarget(output.target())
            .setLayeringTransform(layering.transform).setTextureTransform(texturing.transform());
        texture.apply(setup);if(lightmap.enabled)setup.useLightmap();if(overlay.enabled)setup.useOverlay();
        if(crumbling)setup.affectsCrumbling();if(sort)setup.sortOnUpload();return setup.createRenderSetup();
    }
    private static void unwind(List<VeilRenderState> applied){
        Throwable failure=null;for(int i=applied.size()-1;i>=0;i--)try{applied.get(i).clearRenderState();}catch(Throwable error){if(failure==null)failure=error;else failure.addSuppressed(error);}
        if(failure instanceof RuntimeException error)throw error;if(failure instanceof Error error)throw error;
    }
    public static final class Builder implements VeilRenderTypeBuilder {
        private EmptyTextureStateShard texture=NO_TEXTURE;
        private ShaderStateShard shader=new ShaderStateShard();
        private TransparencyStateShard transparency=NO_TRANSPARENCY;
        private DepthTestStateShard depthTest=LEQUAL_DEPTH_TEST;
        private CullStateShard cull=CULL;
        private LightmapStateShard lightmap=NO_LIGHTMAP;
        private OverlayStateShard overlay=NO_OVERLAY;
        private LayeringStateShard layering=NO_LAYERING;
        private OutputStateShard output=MAIN_TARGET;
        private TexturingStateShard texturing=DEFAULT_TEXTURING;
        private WriteMaskStateShard writeMask=COLOR_DEPTH_WRITE;
        private LineStateShard line=DEFAULT_LINE;
        private ColorLogicStateShard colorLogic=NO_COLOR_LOGIC;
        private final List<VeilRenderState> extras=new ArrayList<>();
        @Override public Builder textureState(EmptyTextureStateShard state){texture=Objects.requireNonNull(state);return this;}
        public Builder setTextureState(EmptyTextureStateShard state){return textureState(state);}
        @Override public Builder shaderState(ShaderStateShard state){shader=Objects.requireNonNull(state);return this;}
        public Builder setShaderState(ShaderStateShard state){return shaderState(state);}
        @Override public Builder transparencyState(TransparencyStateShard state){transparency=Objects.requireNonNull(state);return this;}
        public Builder setTransparencyState(TransparencyStateShard state){return transparencyState(state);}
        @Override public Builder depthTestState(DepthTestStateShard state){depthTest=Objects.requireNonNull(state);return this;}
        public Builder setDepthTestState(DepthTestStateShard state){return depthTestState(state);}
        @Override public Builder cullState(CullStateShard state){cull=Objects.requireNonNull(state);return this;}
        public Builder setCullState(CullStateShard state){return cullState(state);}
        @Override public Builder lightmapState(LightmapStateShard state){lightmap=Objects.requireNonNull(state);return this;}
        public Builder setLightmapState(LightmapStateShard state){return lightmapState(state);}
        @Override public Builder overlayState(OverlayStateShard state){overlay=Objects.requireNonNull(state);return this;}
        public Builder setOverlayState(OverlayStateShard state){return overlayState(state);}
        @Override public Builder layeringState(LayeringStateShard state){layering=Objects.requireNonNull(state);return this;}
        public Builder setLayeringState(LayeringStateShard state){return layeringState(state);}
        @Override public Builder outputState(OutputStateShard state){output=Objects.requireNonNull(state);return this;}
        public Builder setOutputState(OutputStateShard state){return outputState(state);}
        @Override public Builder texturingState(TexturingStateShard state){texturing=Objects.requireNonNull(state);return this;}
        public Builder setTexturingState(TexturingStateShard state){return texturingState(state);}
        @Override public Builder writeMaskState(WriteMaskStateShard state){writeMask=Objects.requireNonNull(state);return this;}
        public Builder setWriteMaskState(WriteMaskStateShard state){return writeMaskState(state);}
        @Override public Builder lineState(LineStateShard state){line=Objects.requireNonNull(state);return this;}
        public Builder setLineState(LineStateShard state){return lineState(state);}
        @Override public Builder colorLogicState(ColorLogicStateShard state){colorLogic=Objects.requireNonNull(state);return this;}
        public Builder setColorLogicState(ColorLogicStateShard state){return colorLogicState(state);}
        @Override public Builder addLayer(VeilRenderState state){extras.add(Objects.requireNonNull(state));return this;}
        @Override public VeilCompositeState create(RenderSetup.OutlineProperty outline){return new VeilCompositeState(this,outline);}
        public VeilCompositeState createCompositeState(boolean outline){return create(outline);}
        public VeilCompositeState createCompositeState(RenderSetup.OutlineProperty outline){return create(outline);}
    }
}
