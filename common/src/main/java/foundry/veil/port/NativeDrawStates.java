package foundry.veil.port;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/** Extra GL operations run after native pipeline setup, then unwind before the next draw. */
public final class NativeDrawStates {
    private NativeDrawStates(){}
    private static final Map<RenderPipeline,Function<NativeDrawContext,NativeProgramBinding.Scope>> STATES=new WeakHashMap<>();
    public static void register(RenderPipeline pipeline,Function<NativeDrawContext,NativeProgramBinding.Scope> state){STATES.put(pipeline,state);}
    private static final ThreadLocal<net.minecraft.client.renderer.rendertype.RenderType> CURRENT=new ThreadLocal<>();
    private static final Map<net.minecraft.client.renderer.rendertype.RenderType,Function<NativeDrawContext,NativeProgramBinding.Scope>> TYPES=new WeakHashMap<>();
    public static void register(net.minecraft.client.renderer.rendertype.RenderType type,Function<NativeDrawContext,NativeProgramBinding.Scope> state){TYPES.put(type,state);}
    public static NativeProgramBinding.Scope enter(net.minecraft.client.renderer.rendertype.RenderType type){
        var previous=CURRENT.get();CURRENT.set(type);return ()->{if(previous==null)CURRENT.remove();else CURRENT.set(previous);};
    }
    public static NativeProgramBinding.Scope open(NativeDrawContext context){
        var pipeline=STATES.get(NativePipelinePrograms.original(context.pipeline()));
        var type=TYPES.get(CURRENT.get());
        NativeProgramBinding.Scope first=pipeline==null?()->{}:pipeline.apply(context);
        try{
            var second=type==null?null:type.apply(context);
            return ()->{try{if(second!=null)second.close();}finally{first.close();}};
        }catch(Throwable failure){try{first.close();}catch(Throwable cleanup){failure.addSuppressed(cleanup);}throw failure;}
    }
}
