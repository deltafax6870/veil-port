package foundry.veil.port;

import foundry.veil.api.client.necromancer.*;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import org.joml.*;
import java.nio.*;
import java.util.Collection;

/** Immutable bone transforms and colors captured before deferred entity submission. */
public final class SkeletonPoseSnapshot extends Skeleton {
    private final Matrix4x3f[] transforms;
    private final Vector4f[] colors;
    private final Object2IntMap<String> layout;
    private SkeletonPoseSnapshot(Matrix4x3f[] transforms,Vector4f[] colors,Object2IntMap<String> layout){this.transforms=transforms;this.colors=colors;this.layout=new it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<>(layout);}
    public static SkeletonPoseSnapshot capture(Skeleton skeleton,Object2IntMap<String> ids,float partial){
        int size=ids.size();var bytes=ByteBuffer.allocateDirect(size*UNIFORM_STRIDE).order(ByteOrder.nativeOrder());
        int depth=java.lang.Math.max(1,skeleton.getMaxDepth());var matrices=new Matrix4x3f[depth];var rotations=new Quaternionf[depth];
        for(int i=0;i<depth;i++){matrices[i]=new Matrix4x3f();rotations[i]=new Quaternionf();}
        skeleton.storeInstancedData(bytes,skeleton.roots,ids,0,new Vector4f(),new Matrix3f(),new Matrix4x3f(),matrices,rotations,partial);
        var transforms=new Matrix4x3f[size];var colors=new Vector4f[size];
        for(int i=0;i<size;i++){
            int p=i*UNIFORM_STRIDE;
            transforms[i]=new Matrix4x3f(bytes.getFloat(p),bytes.getFloat(p+16),bytes.getFloat(p+32),
                bytes.getFloat(p+4),bytes.getFloat(p+20),bytes.getFloat(p+36),bytes.getFloat(p+8),bytes.getFloat(p+24),bytes.getFloat(p+40),
                bytes.getFloat(p+12),bytes.getFloat(p+28),bytes.getFloat(p+44));
            colors[i]=new Vector4f(bytes.getFloat(p+48),bytes.getFloat(p+52),bytes.getFloat(p+56),bytes.getFloat(p+60));
        }
        return new SkeletonPoseSnapshot(transforms,colors,ids);
    }
    @Override public void storeInstancedData(ByteBuffer buffer,Collection<Bone> bones,Object2IntMap<String> ids,int depth,Vector4f color,Matrix3f normal,Matrix4x3f base,Matrix4x3f[] matrices,Quaternionf[] orientations,float partial){
        if(!ids.equals(layout))throw new IllegalArgumentException("Captured pose belongs to a different skin layout");
        int start=buffer.position();var transformed=new Matrix4x3f();
        for(int i=0;i<transforms.length;i++){
            int at=start+i*UNIFORM_STRIDE;base.mul(transforms[i],transformed);transformed.getTransposed(at,buffer);colors[i].get(at+48,buffer);
            transformed.normal(normal).get3x4(at+64,buffer);
        }
    }
}
