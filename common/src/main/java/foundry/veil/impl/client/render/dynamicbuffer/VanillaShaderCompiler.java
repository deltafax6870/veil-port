package foundry.veil.impl.client.render.dynamicbuffer;

import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import com.mojang.blaze3d.shaders.ShaderSource;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.impl.client.render.shader.processor.VanillaShaderProcessor;
import foundry.veil.port.NativePipelinePrograms;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.GL;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Processes real native pipeline shader sources before the device compiles them. */
public final class VanillaShaderCompiler implements NativePipelinePrograms.Compiler {
    private long generation;
    private boolean ready;
    @Override public boolean ready(){return ready;}
    @Override public void sourcesPrepared(){ready=true;generation++;}
    private int compiling;
    public VanillaShaderCompiler(){NativePipelinePrograms.compiler(this);}
    @Override public int activeBuffers(){return VeilRenderSystem.renderer().getDynamicBufferManger().getActiveBuffers();}
    @Override public long generation(){return generation;}
    @Override public GlProgram compile(RenderPipeline pipeline,ShaderSource source,Function<ShaderSource,GlProgram> vanilla){
        RenderSystem.assertOnRenderThread();
        var manager=VeilRenderSystem.renderer().getShaderInjectionManager();
        var vertex=pipeline.getVertexShader();
        String path=vertex.getPath();
        var target=Identifier.fromNamespaceAndPath(vertex.getNamespace(),"shaders/"+(path.startsWith("core/")?path:"core/"+path));
        var replacement=manager.getReplacement(target);
        if(replacement!=null){
            var selected=VeilRenderSystem.renderer().getShaderManager().getShader(replacement);
            if(!(selected instanceof foundry.veil.impl.client.render.shader.program.ShaderProgramImpl impl))
                throw new IllegalStateException("Native shader replacement is unavailable: "+replacement+" for "+pipeline.getLocation());
            var binding=impl.nativeBinding(NativePipelinePrograms.activeBuffers(pipeline));
            if(binding==null)throw new IllegalStateException("Native shader replacement has no active buffer variant: "+replacement);
            return NativePipelinePrograms.borrowed(binding,pipeline);
        }
        var customData=new HashMap<String,Object>();
        compiling++;
        VanillaShaderProcessor.setup(Minecraft.getInstance().getResourceManager());
        try {
            return vanilla.apply((id,type)->{
                String text=foundry.veil.impl.client.render.shader.VeilVanillaShaders.source(pipeline,type,source.get(id,type));if(text==null)return null;
                try {
                    // Native ShaderSource has already expanded imports. Defines must precede parsing,
                    // since conditional declarations affect Veil's AST transformations.
                    text=GlslPreprocessor.injectDefines(text,pipeline.getShaderDefines());
                    Identifier file=type.idConverter().idToFile(id);
                    String processed=VanillaShaderProcessor.modify(customData,pipeline.getLocation().toString(),file,pipeline.getVertexFormat(),
                        NativePipelinePrograms.activeBuffers(pipeline),GlConst.toGl(type),text,GL.getCapabilities());
                    String diagnostic=System.getProperty("veil.port.shaderDump");
                    if(diagnostic!=null && id.getPath().contains("cloud")){
                        var directory=java.nio.file.Path.of(diagnostic);java.nio.file.Files.createDirectories(directory);
                        String key=pipeline.getLocation().getNamespace()+"_"+pipeline.getLocation().getPath().replace('/','_')+"_"+type.getName();
                        java.nio.file.Files.writeString(directory.resolve(key+".original.glsl"),text);java.nio.file.Files.writeString(directory.resolve(key+".processed.glsl"),processed);
                    }
                    return processed;
                } catch(Exception failure){throw new IllegalStateException("Cannot preprocess native shader "+id+" in "+pipeline.getLocation(),failure);}
            });
        } finally {VanillaShaderProcessor.free();compiling--;}
    }
    /** Invalidation selects new cached variants; the device compiles each on first use. */
    public CompletableFuture<Void> reload(){
        RenderSystem.assertOnRenderThread();generation++;NativePipelinePrograms.invalidate();
        return CompletableFuture.completedFuture(null);
    }
    public boolean isCompilingShaders(){return compiling!=0;}
}
