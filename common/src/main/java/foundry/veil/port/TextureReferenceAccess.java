package foundry.veil.port;

import com.mojang.blaze3d.textures.GpuTexture;
import java.util.IdentityHashMap;
import java.util.Map;

/** Suppresses readback copies while output views or closing view metadata are inspected. */
public final class TextureReferenceAccess {
    private static final ThreadLocal<Integer> CLOSING=ThreadLocal.withInitial(()->0);
    private static final ThreadLocal<Map<GpuTexture,Boolean>> OUTPUTS=ThreadLocal.withInitial(IdentityHashMap::new);
    private TextureReferenceAccess() { }
    public static void read(GpuTexture texture){if(CLOSING.get()==0 && !OUTPUTS.get().containsKey(texture) && texture instanceof ReferenceTexture reference)reference.beforeRead();}
    public static void closing(Runnable action){int previous=CLOSING.get();CLOSING.set(previous+1);try{action.run();}finally{if(previous==0)CLOSING.remove();else CLOSING.set(previous);}}
    public interface Scope extends AutoCloseable {@Override void close();}
    public static Scope output(GpuTexture color,GpuTexture depth){
        var previous=OUTPUTS.get();var current=new IdentityHashMap<GpuTexture,Boolean>(previous);
        if(color!=null)current.put(color,true);if(depth!=null)current.put(depth,true);OUTPUTS.set(current);
        return ()->{if(previous.isEmpty())OUTPUTS.remove();else OUTPUTS.set(previous);};
    }
}
