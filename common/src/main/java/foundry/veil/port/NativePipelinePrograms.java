package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderSource;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

/** Native program compilation and buffer variants, with genuine external-owner bindings. */
public final class NativePipelinePrograms {
    private NativePipelinePrograms() { }
    @FunctionalInterface public interface Provider {NativeProgramBinding create(RenderPipeline pipeline,int activeBuffers);}
    public interface Compiler {
        default boolean ready(){return true;}
        default void sourcesPrepared(){}
        int activeBuffers();
        long generation();
        GlProgram compile(RenderPipeline pipeline,ShaderSource source,Function<ShaderSource,GlProgram> vanilla);
    }
    private record Key(long revision,long generation,int buffers) { }
    private record Variant(WeakReference<RenderPipeline> original,Provider provider,Key key) { }
    private static final Map<RenderPipeline,Provider> PROVIDERS=Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<RenderPipeline,Map<Key,RenderPipeline>> VARIANTS=new WeakHashMap<>();
    private static final Map<RenderPipeline,Variant> DETAILS=new WeakHashMap<>();
    private static final AtomicLong REVISION=new AtomicLong();
    private static final Map<RenderPipeline,GlProgram> COMPILED=new WeakHashMap<>();
    private static volatile Compiler compiler;
    public static void register(RenderPipeline pipeline,Provider provider){PROVIDERS.put(Objects.requireNonNull(pipeline),Objects.requireNonNull(provider));REVISION.incrementAndGet();}
    public static void compiler(Compiler value){compiler=value;REVISION.incrementAndGet();}
    public static void invalidate(){RenderSystem.assertOnRenderThread();REVISION.incrementAndGet();var current=compiler;if(current==null || current.ready())RenderSystem.getDevice().clearPipelineCache();}
    public static void cleared(){VARIANTS.clear();DETAILS.clear();COMPILED.clear();}
    public static RenderPipeline effective(RenderPipeline input){
        var detail=DETAILS.get(input);var original=detail==null?input:detail.original().get();if(original==null)original=input;
        var provider=PROVIDERS.get(original);if(provider==null && detail!=null)provider=detail.provider();
        var current=compiler;if(current!=null && !current.ready())current=null;if(provider==null && current==null)return original;
        var key=new Key(REVISION.get(),current==null?0:current.generation(),current==null?0:current.activeBuffers());
        var variants=VARIANTS.computeIfAbsent(original,ignored->new HashMap<>());var result=variants.get(key);if(result!=null)return result;
        String token="VEIL_PIPELINE_"+HexFormat.of().formatHex(original.getLocation().toString().getBytes(StandardCharsets.UTF_8));
        result=original.toBuilder().withShaderDefine(token,1).withShaderDefine("VEIL_ACTIVE_BUFFERS",key.buffers())
                .withShaderDefine("VEIL_SHADER_REVISION",(int)key.revision()).withShaderDefine("VEIL_SOURCE_GENERATION",(int)key.generation()).build();
        variants.put(key,result);DETAILS.put(result,new Variant(new WeakReference<>(original),provider,key));return result;
    }
    public static Map<RenderPipeline,GlProgram> compiledPrograms(){return Map.copyOf(COMPILED);}
    public static GlProgram compile(RenderPipeline pipeline,ShaderSource source,Function<ShaderSource,GlProgram> vanilla){
        GlProgram result=compileOwned(pipeline,source,vanilla);if(result!=GlProgram.INVALID_PROGRAM)COMPILED.put(pipeline,result);return result;
    }
    public static GlProgram borrowed(NativeProgramBinding binding,RenderPipeline pipeline){
        BorrowedGlProgram program;
        try{program=new BorrowedGlProgram(binding,pipeline.getLocation().toString());}
        catch(Throwable failure){binding.released();throw failure;}
        try{program.setupUniforms(pipeline.getUniforms(),pipeline.getSamplers());return program;}
        catch(Throwable failure){program.close();throw failure;}
    }
    private static GlProgram compileOwned(RenderPipeline pipeline,ShaderSource source,Function<ShaderSource,GlProgram> vanilla){
        var detail=DETAILS.get(pipeline);var provider=detail==null?PROVIDERS.get(pipeline):detail.provider();
        if(provider!=null){
            var binding=provider.create(pipeline,detail==null?0:detail.key().buffers());
            if(binding==null)return GlProgram.INVALID_PROGRAM;
            return borrowed(binding,pipeline);
        }
        var current=compiler;return current==null || !current.ready()?vanilla.apply(source):current.compile(pipeline,source,vanilla);
    }
    public static void sourcesPrepared(){var current=compiler;if(current!=null)current.sourcesPrepared();}
    public static RenderPipeline original(RenderPipeline pipeline){var detail=DETAILS.get(pipeline);if(detail==null)return pipeline;var original=detail.original().get();return original==null?pipeline:original;}
    public static int activeBuffers(RenderPipeline pipeline){var value=DETAILS.get(pipeline);return value==null?0:value.key().buffers();}
}
