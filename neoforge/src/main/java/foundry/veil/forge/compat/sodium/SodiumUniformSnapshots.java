package foundry.veil.forge.compat.sodium;
import com.mojang.blaze3d.buffers.*;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.joml.*;
import java.util.*;
/** CPU copies of the exact Sodium matrix range written to its native uniform arena. */
public final class SodiumUniformSnapshots {
    private SodiumUniformSnapshots(){}
    private static final Map<GpuBuffer,Long2ObjectOpenHashMap<Matrix3f>> NORMALS=new WeakHashMap<>();
    public static void capture(GpuBufferSlice slice,Matrix4fc view){NORMALS.computeIfAbsent(slice.buffer(),ignored->new Long2ObjectOpenHashMap<>()).put(slice.offset(),view.normal(new Matrix3f()));}
    public static Matrix3fc normal(GpuBufferSlice slice){
        var ranges=NORMALS.get(slice.buffer());var value=ranges==null?null:ranges.get(slice.offset());
        if(value==null || slice.buffer().isClosed())throw new IllegalStateException("Sodium uniform range has no live matrix snapshot");return value;
    }
}
