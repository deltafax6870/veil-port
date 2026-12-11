package foundry.veil.port;

import foundry.veil.api.client.render.shader.uniform.UniformView;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import org.joml.*;

/** Maps captured native buffer values to active compatibility scalars in custom GLSL. */
public final class ProgramDefaultUniforms {
    private ProgramDefaultUniforms() { }
    public static boolean known(String name) {
        return NAMES.contains(name) || name.startsWith("VeilBlockFaceBrightness[");
    }
    private static final Set<String> NAMES=Set.of("ModelViewMat","ProjMat","NormalMat","ColorModulator","TextureMat","ChunkOffset",
            "ScreenSize","GameTime","LineWidth","FogColor","FogStart","FogEnd","FogShape","Light0_Direction","Light1_Direction","VeilRenderTime",
            "FogEnvironmentalStart","FogEnvironmentalEnd","FogRenderDistanceStart","FogRenderDistanceEnd","FogSkyEnd","FogCloudEnd","VeilInverseProjection","VeilViewport");
    public static void apply(Function<String,UniformView> uniforms,Supplier<Matrix4fc> model,Supplier<Matrix4fc> projection) {
        var inverse=uniforms.apply("VeilInverseProjection");if(inverse!=null)inverse.set(new Matrix4f(projection.get()).invert());
        var viewport=uniforms.apply("VeilViewport");if(viewport!=null){int[] bounds=new int[4];org.lwjgl.opengl.GL11C.glGetIntegerv(org.lwjgl.opengl.GL11C.GL_VIEWPORT,bounds);viewport.set((float)bounds[0],(float)bounds[1],(float)bounds[2],(float)bounds[3]);}
        UniformView value=uniforms.apply("ModelViewMat");if(value!=null)value.set(new Matrix4f(model.get()));
        value=uniforms.apply("ProjMat");if(value!=null)value.set(new Matrix4f(projection.get()));
        value=uniforms.apply("NormalMat");if(value!=null)value.set(model.get().normal(new Matrix3f()));
        var color=uniforms.apply("ColorModulator");var texture=uniforms.apply("TextureMat");var offset=uniforms.apply("ChunkOffset");
        if(color!=null || texture!=null || offset!=null){
            var state=NativeUniformState.dynamic();
            if(color!=null)color.set(new Vector4f(state.color()));if(texture!=null)texture.set(new Matrix4f(state.textureMatrix()));if(offset!=null)offset.set(new Vector3f(state.offset()));
        }
        var screen=uniforms.apply("ScreenSize");var time=uniforms.apply("GameTime");
        if(screen!=null || time!=null){var state=NativeUniformState.globals();if(screen!=null)screen.set((float)state.width(),(float)state.height());if(time!=null)time.set(state.gameTime());}
        var first=uniforms.apply("Light0_Direction");var second=uniforms.apply("Light1_Direction");
        if(first!=null || second!=null){var state=NativeUniformState.lights();if(first!=null)first.set(new Vector3f(state.first()));if(second!=null)second.set(new Vector3f(state.second()));}
        value=uniforms.apply("LineWidth");if(value!=null)value.set(org.lwjgl.opengl.GL11C.glGetFloat(org.lwjgl.opengl.GL11C.GL_LINE_WIDTH));
        value=uniforms.apply("VeilRenderTime");if(value!=null)value.set((System.currentTimeMillis()%3_600_000L)/1000f);
        String[] fogNames={"FogColor","FogStart","FogEnd","FogShape","FogEnvironmentalStart","FogEnvironmentalEnd","FogRenderDistanceStart","FogRenderDistanceEnd","FogSkyEnd","FogCloudEnd"};
        UniformView[] fogViews=new UniformView[fogNames.length];boolean needsFog=false;
        for(int i=0;i<fogNames.length;i++){fogViews[i]=uniforms.apply(fogNames[i]);needsFog|=fogViews[i]!=null;}
        if(needsFog){
            var state=NativeUniformState.fog();
            if(fogViews[0]!=null)fogViews[0].set(new Vector4f(state.color()));
            // Legacy single-range shaders use the nearer limit; new names expose both native ranges.
            if(fogViews[1]!=null)fogViews[1].set(java.lang.Math.min(state.environmentalStart(),state.distanceStart()));
            if(fogViews[2]!=null)fogViews[2].set(java.lang.Math.min(state.environmentalEnd(),state.distanceEnd()));
            if(fogViews[3]!=null)fogViews[3].set(state.environmentalEnd()<=state.distanceEnd()?0:1);
            float[] ranges={state.environmentalStart(),state.environmentalEnd(),state.distanceStart(),state.distanceEnd(),state.skyEnd(),state.cloudEnd()};
            for(int i=0;i<ranges.length;i++)if(fogViews[i+4]!=null)fogViews[i+4].set(ranges[i]);
        }
        UniformView[] faces=new UniformView[6];boolean needsFaces=false;
        for(int i=0;i<faces.length;i++){faces[i]=uniforms.apply("VeilBlockFaceBrightness["+i+"]");needsFaces|=faces[i]!=null;}
        if(needsFaces){
            var level=net.minecraft.client.Minecraft.getInstance().level;
            if(level!=null)for(var direction:net.minecraft.core.Direction.values()){
                var face=faces[direction.get3DDataValue()];if(face!=null)face.set(level.cardinalLighting().byFace(direction));
            }
        }
    }
}
