package portchecks;
import foundry.veil.api.client.necromancer.*;
import foundry.veil.port.SkeletonPoseSnapshot;
import it.unimi.dsi.fastutil.objects.*;
import org.joml.*;
import java.nio.*;
public final class SkeletonSnapshotChecks {
    private static int checks;
    private static void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
    private static ByteBuffer store(Skeleton skeleton,Object2IntMap<String> ids,Matrix4x3f base,float partial,int offset){
        var buffer=ByteBuffer.allocateDirect(offset+ids.size()*Skeleton.UNIFORM_STRIDE).order(ByteOrder.nativeOrder());buffer.position(offset);
        int depth=skeleton.getMaxDepth();var matrices=new Matrix4x3f[depth];var orientations=new Quaternionf[depth];
        for(int i=0;i<depth;i++){matrices[i]=new Matrix4x3f();orientations[i]=new Quaternionf();}
        skeleton.storeInstancedData(buffer,skeleton.roots,ids,0,new Vector4f(),new Matrix3f(),base,matrices,orientations,partial);return buffer;
    }
    private static void same(ByteBuffer expected,ByteBuffer actual,int offset,int bytes){
        for(int i=0;i<bytes;i+=4){float a=expected.getFloat(i),b=actual.getFloat(offset+i);check(Float.isFinite(b)&&java.lang.Math.abs(a-b)<.0002f,"Captured pose changed uniform field "+i+": "+a+" != "+b);}
    }
    public static void main(String[] args){
        var skeleton=new Skeleton(){};
        var root=new Bone("root");var child=new Bone("child"){
            @Override public void getLocalTransform(Matrix4x3f matrix,Quaternionf orientation,float partial){super.getLocalTransform(matrix,orientation,partial);matrix.rotateZ(partial*.25f);}
        };
        root.position.set(1,2,3);root.previousPosition.set(-1,0,1);root.rotation.rotateXYZ(.2f,.4f,-.1f);root.size.set(2,1,3);
        child.position.set(4,-2,1);child.previousPosition.set(1,3,2);child.rotationPoint.set(.1f,.2f,.3f);child.rotation.rotateXYZ(-.4f,.1f,.7f);child.color.set(.2f,.4f,.6f,.8f);
        root.addChild(child);skeleton.addBone(root);skeleton.addBone(child);skeleton.buildRoots();
        var ids=new Object2IntOpenHashMap<String>();ids.defaultReturnValue(-1);ids.put("root",0);ids.put("child",1);
        float partial=.37f;var snapshot=SkeletonPoseSnapshot.capture(skeleton,ids,partial);
        var base=new Matrix4x3f().translation(5,6,7).rotateXYZ(.3f,-.6f,.2f).scale(1.5f,.7f,2);
        var expected=store(skeleton,ids,base,partial,0);same(expected,store(snapshot,ids,base,0,0),0,ids.size()*Skeleton.UNIFORM_STRIDE);
        same(expected,store(snapshot,ids,base,0,112),112,ids.size()*Skeleton.UNIFORM_STRIDE);
        root.position.set(999);child.rotation.identity();child.color.zero();skeleton.bones.clear();
        same(expected,store(snapshot,ids,base,1,0),0,ids.size()*Skeleton.UNIFORM_STRIDE);
        var wrong=new Object2IntOpenHashMap<String>();wrong.put("root",1);wrong.put("child",0);
        try{store(snapshot,wrong,base,0,0);throw new AssertionError("Mismatched skin layout was accepted");}catch(IllegalArgumentException expectedFailure){checks++;}
        System.out.println(checks+" real bone uniform snapshot checks passed");
    }
}
