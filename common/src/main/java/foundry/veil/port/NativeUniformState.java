package foundry.veil.port;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import org.joml.*;

/** CPU snapshots of the exact values written to native uniform buffers; never reads GPU memory. */
public final class NativeUniformState {
    private NativeUniformState() { }
    private static final Map<GpuBuffer,Matrix4f> PROJECTIONS=new WeakHashMap<>();
    private static final Map<GpuBuffer,Long2ObjectOpenHashMap<Dynamic>> DYNAMICS=new WeakHashMap<>();
    private static final Map<GpuBuffer,Long2ObjectOpenHashMap<Lights>> LIGHTS=new WeakHashMap<>();
    private static final Map<GpuBuffer,Fog> FOGS=new WeakHashMap<>();
    private static final Map<GpuBuffer,Globals> GLOBALS=new WeakHashMap<>();
    private static GpuBufferSlice boundDynamic;
    private static GpuBufferSlice boundChunk;
    private static boolean drawUsesChunk;
    private static Map<String,GpuBufferSlice> drawBindings;
    public static void withBindings(Map<String,GpuBufferSlice> bindings,boolean useChunk,Runnable task) {
        RenderSystem.assertOnRenderThread();var previous=drawBindings;boolean oldChunk=drawUsesChunk;drawBindings=bindings;drawUsesChunk=useChunk;
        try{task.run();}finally{drawBindings=previous;drawUsesChunk=oldChunk;}
    }
    private static GpuBufferSlice binding(String name,GpuBufferSlice fallback) {
        return drawBindings==null?fallback:drawBindings.getOrDefault(name,fallback);
    }
    public record Dynamic(Matrix4fc modelView,Vector4fc color,Vector3fc offset,Matrix4fc textureMatrix) { }
    public record Lights(Vector3fc first,Vector3fc second) { }
    public record Fog(Vector4fc color,float environmentalStart,float environmentalEnd,float distanceStart,float distanceEnd,float skyEnd,float cloudEnd) { }
    public record Globals(int width,int height,float gameTime) { }
    public static final Fog NO_FOG=new Fog(new Vector4f(),Float.MAX_VALUE,Float.MAX_VALUE,Float.MAX_VALUE,Float.MAX_VALUE,Float.MAX_VALUE,Float.MAX_VALUE);
    private static final Dynamic DEFAULT_DYNAMIC=new Dynamic(new Matrix4f(),new Vector4f(1),new Vector3f(),new Matrix4f());
    private static final Lights DEFAULT_LIGHTS=new Lights(new Vector3f(),new Vector3f());

    public static void projection(GpuBuffer buffer,Matrix4fc matrix) {
        RenderSystem.assertOnRenderThread();PROJECTIONS.computeIfAbsent(buffer,ignored->new Matrix4f()).set(matrix);
    }
    public static Matrix4f projection() {
        RenderSystem.assertOnRenderThread();var slice=binding("Projection",RenderSystem.getProjectionMatrixBuffer());
        if(slice==null)return new Matrix4f();
        var value=PROJECTIONS.get(slice.buffer());
        if(value==null || slice.buffer().isClosed())throw new IllegalStateException("Projection buffer has no live CPU matrix snapshot");
        return new Matrix4f(value);
    }
    public static void dynamic(GpuBufferSlice slice,Matrix4fc modelView,Vector4fc color,Vector3fc offset,Matrix4fc textureMatrix) {
        RenderSystem.assertOnRenderThread();
        var values=DYNAMICS.computeIfAbsent(slice.buffer(),ignored->new Long2ObjectOpenHashMap<>());
        Dynamic old=values.get(slice.offset());
        if(old==null)values.put(slice.offset(),new Dynamic(new Matrix4f(modelView),new Vector4f(color),new Vector3f(offset),new Matrix4f(textureMatrix)));
        else {((Matrix4f)old.modelView()).set(modelView);((Vector4f)old.color()).set(color);((Vector3f)old.offset()).set(offset);((Matrix4f)old.textureMatrix()).set(textureMatrix);}
    }
    public static GpuBufferSlice boundDynamic() {RenderSystem.assertOnRenderThread();return boundDynamic;}
    public record TransformBinding(boolean chunk,GpuBufferSlice slice) { }
    public static TransformBinding transformBinding(){RenderSystem.assertOnRenderThread();return new TransformBinding(boundChunk!=null,boundChunk!=null?boundChunk:boundDynamic);}
    public static void restoreTransform(TransformBinding binding){if(binding.chunk())bindChunk(binding.slice());else bindDynamic(binding.slice());}
    public static void bindDynamic(GpuBufferSlice slice) {RenderSystem.assertOnRenderThread();boundDynamic=slice;boundChunk=null;}
    public static void bindChunk(GpuBufferSlice slice) {RenderSystem.assertOnRenderThread();boundChunk=slice;boundDynamic=null;}
    public static Dynamic dynamic() {
        RenderSystem.assertOnRenderThread();
        var chunk=drawBindings==null?boundChunk:(drawUsesChunk?drawBindings.get("ChunkSection"):null);
        var slice=chunk!=null?chunk:binding("DynamicTransforms",boundDynamic);
        if(slice==null)return DEFAULT_DYNAMIC;
        var values=DYNAMICS.get(slice.buffer());var value=values==null?null:values.get(slice.offset());
        if(value==null || slice.buffer().isClosed())throw new IllegalStateException("Transform buffer has no live CPU snapshot");return value;
    }

    public static void lights(GpuBuffer buffer,long offset,Vector3fc first,Vector3fc second) {
        RenderSystem.assertOnRenderThread();LIGHTS.computeIfAbsent(buffer,ignored->new Long2ObjectOpenHashMap<>())
                .put(offset,new Lights(new Vector3f(first),new Vector3f(second)));
    }
    public static Lights lights() {
        RenderSystem.assertOnRenderThread();var slice=binding("Lighting",RenderSystem.getShaderLights());if(slice==null)return DEFAULT_LIGHTS;
        var values=LIGHTS.get(slice.buffer());var value=values==null?null:values.get(slice.offset());
        if(value==null || slice.buffer().isClosed())throw new IllegalStateException("Lighting buffer has no live CPU snapshot");return value;
    }
    public static void fog(GpuBuffer buffer,Fog value) {RenderSystem.assertOnRenderThread();FOGS.put(buffer,value);}
    public static Fog fog() {
        RenderSystem.assertOnRenderThread();var slice=binding("Fog",RenderSystem.getShaderFog());if(slice==null)return NO_FOG;
        var value=FOGS.get(slice.buffer());if(value==null || slice.buffer().isClosed())throw new IllegalStateException("Fog buffer has no live CPU snapshot");return value;
    }
    public static void globals(GpuBuffer buffer,int width,int height,float gameTime) {
        RenderSystem.assertOnRenderThread();GLOBALS.put(buffer,new Globals(width,height,gameTime));
    }
    public static Globals globals() {
        RenderSystem.assertOnRenderThread();var selected=drawBindings==null?null:drawBindings.get("Globals");
        var buffer=selected!=null?selected.buffer():RenderSystem.getGlobalSettingsUniform();
        if(buffer==null)return new Globals(1,1,0);
        var value=GLOBALS.get(buffer);if(value==null || buffer.isClosed())throw new IllegalStateException("Global uniform buffer has no live CPU snapshot");return value;
    }
}
