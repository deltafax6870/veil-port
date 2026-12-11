package foundry.veil.api.client.render.rendertype;

import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import java.util.*;
import java.util.function.Supplier;
import static org.lwjgl.opengl.GL11C.*;

/** Veil-owned render composition. Declarative state is lowered to native immutable pipelines. */
public class VeilRenderState {
    protected final String name;
    private final Runnable setup,clear;
    public VeilRenderState(String name,Runnable setup,Runnable clear){this.name=name;this.setup=setup;this.clear=clear;}
    protected VeilRenderState(String name){this(name,()->{},()->{});}
    public String getName(){return name;}
    public void setupRenderState(){setup.run();}
    public void clearRenderState(){clear.run();}
    public boolean immediate(){return getClass()==VeilRenderState.class;}
    @Override public String toString(){return name;}
    public static class EmptyTextureStateShard extends VeilRenderState {
        public EmptyTextureStateShard(){super("texture");}
        public EmptyTextureStateShard(Runnable setup,Runnable clear){super("texture",setup,clear);}
        public void apply(RenderSetup.RenderSetupBuilder builder){}
        public List<String> samplers(){return List.of();}
        public Optional<Identifier> cutoutTexture(){return Optional.empty();}
    }
    public static class TextureStateShard extends EmptyTextureStateShard {
        private final Identifier texture;private final boolean blur,mipmap;
        public TextureStateShard(Identifier texture,boolean blur,boolean mipmap){this.texture=Objects.requireNonNull(texture);this.blur=blur;this.mipmap=mipmap;}
        @Override public void apply(RenderSetup.RenderSetupBuilder builder){builder.withTexture("Sampler0",texture,()->RenderSystem.getSamplerCache().getRepeat(blur?FilterMode.LINEAR:FilterMode.NEAREST,mipmap));}
        @Override public List<String> samplers(){return List.of("Sampler0");}
        @Override public Optional<Identifier> cutoutTexture(){return Optional.of(texture);}
    }
    public static class MultiTextureStateShard extends EmptyTextureStateShard {
        private final List<TextureStateShard> textures;
        private MultiTextureStateShard(List<TextureStateShard> textures){this.textures=List.copyOf(textures);}
        public static Builder builder(){return new Builder();}
        @Override public void apply(RenderSetup.RenderSetupBuilder builder){for(int i=0;i<textures.size();i++){var texture=textures.get(i);builder.withTexture("Sampler"+i,texture.texture,()->RenderSystem.getSamplerCache().getRepeat(texture.blur?FilterMode.LINEAR:FilterMode.NEAREST,texture.mipmap));}}
        @Override public List<String> samplers(){return java.util.stream.IntStream.range(0,textures.size()).mapToObj(i->"Sampler"+i).toList();}
        @Override public Optional<Identifier> cutoutTexture(){return textures.isEmpty()?Optional.empty():textures.getFirst().cutoutTexture();}
        public static final class Builder {private final List<TextureStateShard> textures=new ArrayList<>();public Builder add(Identifier id,boolean blur,boolean mipmap){textures.add(new TextureStateShard(id,blur,mipmap));return this;}public MultiTextureStateShard build(){return new MultiTextureStateShard(textures);}}
    }
    public static class ShaderStateShard extends VeilRenderState {
        private final Supplier<RenderPipeline> pipeline;
        public ShaderStateShard(){this(()->RenderPipelines.DEBUG_FILLED_BOX);}
        public ShaderStateShard(Supplier<RenderPipeline> pipeline){super("shader");this.pipeline=pipeline;}
        public RenderPipeline pipeline(){return Objects.requireNonNull(pipeline.get(),"Missing native shader pipeline");}
    }
    public static class TransparencyStateShard extends VeilRenderState {
        final Optional<BlendFunction> blend;
        public TransparencyStateShard(String name,BlendFunction blend){super(name);this.blend=Optional.ofNullable(blend);}
    }
    public static class DepthTestStateShard extends VeilRenderState {
        final CompareOp compare;
        public DepthTestStateShard(String name,int function){super(name);compare=switch(function){case GL_NEVER->CompareOp.NEVER_PASS;case GL_LESS->CompareOp.LESS_THAN;case GL_EQUAL->CompareOp.EQUAL;case GL_LEQUAL->CompareOp.LESS_THAN_OR_EQUAL;case GL_GREATER->CompareOp.GREATER_THAN;case GL_NOTEQUAL->CompareOp.NOT_EQUAL;case GL_GEQUAL->CompareOp.GREATER_THAN_OR_EQUAL;case GL_ALWAYS->CompareOp.ALWAYS_PASS;default->throw new IllegalArgumentException("Unknown depth comparison "+function);};}
    }
    public static class CullStateShard extends VeilRenderState {final boolean cull;public CullStateShard(boolean cull){super(cull?"cull":"no_cull");this.cull=cull;}}
    public static class LightmapStateShard extends VeilRenderState {final boolean enabled;public LightmapStateShard(boolean enabled){super("lightmap");this.enabled=enabled;}}
    public static class OverlayStateShard extends VeilRenderState {final boolean enabled;public OverlayStateShard(boolean enabled){super("overlay");this.enabled=enabled;}}
    public static class LayeringStateShard extends VeilRenderState {
        final LayeringTransform transform;final boolean polygonOffset;
        public LayeringStateShard(String name,LayeringTransform transform,boolean polygonOffset){super(name);this.transform=transform;this.polygonOffset=polygonOffset;}
    }
    public static class OutputStateShard extends VeilRenderState {
        private final OutputTarget target;
        public OutputStateShard(String name,OutputTarget target){super(name);this.target=target;}
        public OutputStateShard(String name,Runnable setup,Runnable clear){super(name,setup,clear);target=OutputTarget.MAIN_TARGET;}
        public OutputTarget target(){return target;}
    }
    public static class TexturingStateShard extends VeilRenderState {
        private final TextureTransform transform;
        public TexturingStateShard(String name,Supplier<Matrix4f> matrix){super(name);transform=new TextureTransform(name,matrix);}
        public TextureTransform transform(){return transform;}
    }
    public static class WriteMaskStateShard extends VeilRenderState {
        final boolean color,depth;public WriteMaskStateShard(boolean color,boolean depth){super("write_mask");this.color=color;this.depth=depth;}
    }
    public static class LineStateShard extends VeilRenderState {
        private final OptionalDouble width;
        public LineStateShard(OptionalDouble width){super("line_width");this.width=width;}
        @Override public boolean immediate(){return true;}
        @Override public void setupRenderState(){glLineWidth((float)width.orElseGet(()->Math.max(2.5,net.minecraft.client.Minecraft.getInstance().getWindow().getWidth()/1920.0*2.5)));}
    }
    public static class ColorLogicStateShard extends VeilRenderState {
        public ColorLogicStateShard(String name,Runnable setup,Runnable clear){super(name,setup,clear);}
        @Override public boolean immediate(){return true;}
    }
    public static final EmptyTextureStateShard NO_TEXTURE=new EmptyTextureStateShard();
    public static final ShaderStateShard RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER=new ShaderStateShard(()->RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE);
    public static final TransparencyStateShard NO_TRANSPARENCY=new TransparencyStateShard("opaque",null),
        ADDITIVE_TRANSPARENCY=new TransparencyStateShard("additive",BlendFunction.ADDITIVE),
        LIGHTNING_TRANSPARENCY=new TransparencyStateShard("lightning",BlendFunction.LIGHTNING),
        GLINT_TRANSPARENCY=new TransparencyStateShard("glint",BlendFunction.GLINT),
        CRUMBLING_TRANSPARENCY=new TransparencyStateShard("crumbling",new BlendFunction(com.mojang.blaze3d.platform.SourceFactor.DST_COLOR,com.mojang.blaze3d.platform.DestFactor.SRC_COLOR,com.mojang.blaze3d.platform.SourceFactor.ONE,com.mojang.blaze3d.platform.DestFactor.ZERO)),
        TRANSLUCENT_TRANSPARENCY=new TransparencyStateShard("translucent",BlendFunction.TRANSLUCENT);
    public static final DepthTestStateShard NO_DEPTH_TEST=new DepthTestStateShard("always",GL_ALWAYS),EQUAL_DEPTH_TEST=new DepthTestStateShard("equal",GL_EQUAL),LEQUAL_DEPTH_TEST=new DepthTestStateShard("lequal",GL_LEQUAL),GREATER_DEPTH_TEST=new DepthTestStateShard("greater",GL_GREATER);
    public static final CullStateShard CULL=new CullStateShard(true),NO_CULL=new CullStateShard(false);
    public static final LightmapStateShard LIGHTMAP=new LightmapStateShard(true),NO_LIGHTMAP=new LightmapStateShard(false);
    public static final OverlayStateShard OVERLAY=new OverlayStateShard(true),NO_OVERLAY=new OverlayStateShard(false);
    public static final LayeringStateShard NO_LAYERING=new LayeringStateShard("no_layering",LayeringTransform.NO_LAYERING,false),POLYGON_OFFSET_LAYERING=new LayeringStateShard("polygon_offset",LayeringTransform.NO_LAYERING,true),VIEW_OFFSET_Z_LAYERING=new LayeringStateShard("view_offset",LayeringTransform.VIEW_OFFSET_Z_LAYERING,false);
    public static final OutputStateShard MAIN_TARGET=new OutputStateShard("main_target",OutputTarget.MAIN_TARGET),OUTLINE_TARGET=new OutputStateShard("outline_target",OutputTarget.OUTLINE_TARGET),WEATHER_TARGET=new OutputStateShard("weather_target",OutputTarget.WEATHER_TARGET),ITEM_ENTITY_TARGET=new OutputStateShard("item_entity_target",OutputTarget.ITEM_ENTITY_TARGET);
    public static final TexturingStateShard DEFAULT_TEXTURING=new TexturingStateShard("default_texturing",Matrix4f::new);
    public static final WriteMaskStateShard COLOR_DEPTH_WRITE=new WriteMaskStateShard(true,true),COLOR_WRITE=new WriteMaskStateShard(true,false),DEPTH_WRITE=new WriteMaskStateShard(false,true);
    public static final LineStateShard DEFAULT_LINE=new LineStateShard(OptionalDouble.of(1));
    public static final ColorLogicStateShard NO_COLOR_LOGIC=new ColorLogicStateShard("no_color_logic",()->glDisable(GL_COLOR_LOGIC_OP),()->{});
}
