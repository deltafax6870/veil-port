package portchecks.gpu;

import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.port.*;
import java.util.OptionalInt;
import java.util.concurrent.atomic.*;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL20C.*;
import static org.lwjgl.opengl.GL30C.*;

/** Tests genuine external ownership and native source-processor pipeline variants. */
public final class NativeProgramRegistryChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    private static final String VERTEX="#version 150\nvoid main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=vec4(p*2.0-1.0,0.0,1.0);}";
    private static final String GREEN="#version 150\nout vec4 Color;void main(){Color=vec4(0.0,1.0,0.0,1.0);}";
    private static int shader(int type,String source){int id=glCreateShader(type);glShaderSource(id,source);glCompileShader(id);check(glGetShaderi(id,GL_COMPILE_STATUS)==GL_TRUE,glGetShaderInfoLog(id));return id;}
    private static int external(){
        int vertex=shader(GL_VERTEX_SHADER,VERTEX),fragment=shader(GL_FRAGMENT_SHADER,"#version 150\nuniform vec4 OwnedColor;out vec4 Color;void main(){Color=OwnedColor;}");
        int program=glCreateProgram();glAttachShader(program,vertex);glAttachShader(program,fragment);glLinkProgram(program);glDeleteShader(vertex);glDeleteShader(fragment);
        check(glGetProgrami(program,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(program));return program;
    }
    private static RenderPipeline pipeline(String name,String source){return RenderPipeline.builder().withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check",name))
            .withVertexShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check",source))
            .withFragmentShader(net.minecraft.resources.Identifier.fromNamespaceAndPath("veil_check",source))
            .withVertexFormat(DefaultVertexFormat.EMPTY,VertexFormat.Mode.TRIANGLES).withCull(false).build();}
    private static void color(RenderTarget target,int red,int green,int blue){
        int previous=glGetInteger(GL_TEXTURE_BINDING_2D);
        try(var stack=MemoryStack.stackPush();var pack=PixelPackScope.open()){
            org.lwjgl.opengl.GL15C.glBindBuffer(org.lwjgl.opengl.GL21C.GL_PIXEL_PACK_BUFFER,0);
            GlStateManager._bindTexture(NativeRenderTargets.colorTexture(target));var pixels=stack.malloc(64);glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            check(Byte.toUnsignedInt(pixels.get(0))==red && Byte.toUnsignedInt(pixels.get(1))==green && Byte.toUnsignedInt(pixels.get(2))==blue,"Native pipeline variant must render its genuine expected program/source color");
        }finally{GlStateManager._bindTexture(previous);}
    }
    private static void draw(RenderTarget target,RenderPipeline pipeline){try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Native registry fixture",target.getColorTextureView(),OptionalInt.of(0))){pass.setPipeline(pipeline);pass.draw(0,3);}}
    public static int run(){
        var device=RenderSystem.getDevice();var target=new RenderTarget("External program ownership fixture",false){};target.createBuffers(4,4);
        int owned=external(),location=glGetUniformLocation(owned,"OwnedColor");
        var live=new AtomicBoolean(true);var failOpen=new AtomicBoolean();var opens=new AtomicInteger();var closes=new AtomicInteger();var releases=new AtomicInteger();
        var mask=new AtomicInteger();var generation=new AtomicLong();
        var borrowed=pipeline("registry_borrowed","registry_owned_program");
        try{
            NativePipelinePrograms.register(borrowed,(info,buffers)->new NativeProgramBinding(){
                public int getProgram(){return owned;}
                public boolean alive(){return live.get();}
                public Scope open(NativeDrawContext context){
                    if(failOpen.get())throw new IllegalStateException("owned lifecycle fixture failure");
                    if (opens.get()==0) NativeDrawContextAllocationChecks.run(context);
                    opens.incrementAndGet();glUniform4f(location,buffers==0?1:0,0,buffers==0?0:1,1);
                    return ()->{closes.incrementAndGet();ExternalProgramBinding.use(0);};
                }
                public void released(){releases.incrementAndGet();}
            });
            NativePipelinePrograms.compiler(new NativePipelinePrograms.Compiler(){
                public int activeBuffers(){return mask.get();}
                public long generation(){return generation.get();}
                public com.mojang.blaze3d.opengl.GlProgram compile(RenderPipeline info,com.mojang.blaze3d.shaders.ShaderSource source,java.util.function.Function<com.mojang.blaze3d.shaders.ShaderSource,com.mojang.blaze3d.opengl.GlProgram> vanilla){
                    if(!info.getLocation().getPath().startsWith("registry_processed"))return vanilla.apply(source);
                    return vanilla.apply((id,type)->{var text=source.get(id,type);if(text==null || type!=ShaderType.FRAGMENT)return text;
                        String replacement=info.getLocation().getPath().endsWith("red")?(generation.get()==0?"1.0,0.0,0.0,1.0":"0.0,1.0,0.0,1.0"):"0.0,0.0,1.0,1.0";
                        return text.replace("0.0,1.0,0.0,1.0",replacement);
                    });
                }
            });
            var first=(GlRenderPipeline)device.precompilePipeline(borrowed,(id,type)->type==ShaderType.VERTEX?VERTEX:GREEN);
            check(first.program() instanceof BorrowedGlProgram && first.program().getProgramId()==owned,"Native compilation must borrow the actual linked owner instead of allocating a dummy shader");
            draw(target,borrowed);color(target,255,0,0);
            mask.set(1);var second=(GlRenderPipeline)device.precompilePipeline(borrowed,(id,type)->type==ShaderType.VERTEX?VERTEX:GREEN);
            check(second.program()!=first.program() && second.program().getProgramId()==owned,"Buffer variants must have independent native metadata while retaining external ownership");
            draw(target,borrowed);color(target,0,0,255);
            mask.set(0);check(((GlRenderPipeline)device.precompilePipeline(borrowed,(id,type)->type==ShaderType.VERTEX?VERTEX:GREEN)).program()==first.program(),"Switching buffer variants must reuse their already compiled native views");
            failOpen.set(true);
            try{draw(target,borrowed);throw new AssertionError("Expected lifecycle failure");}catch(IllegalStateException expected){check(expected.getMessage().equals("owned lifecycle fixture failure"),"Lifecycle failures must retain their original cause");}
            failOpen.set(false);draw(target,borrowed);color(target,255,0,0);
            check(opens.get()==closes.get(),"Every successful external draw scope must close exactly once");
            device.clearPipelineCache();
            check(glIsProgram(owned) && releases.get()==2,"Clearing native variants must release metadata without deleting their external GL owner");
            var red=pipeline("registry_processed_red","registry_shared_source");var blue=pipeline("registry_processed_blue","registry_shared_source");
            check(device.precompilePipeline(red,(id,type)->type==ShaderType.VERTEX?VERTEX:GREEN).isValid(),"Processed red native shader must compile");
            check(device.precompilePipeline(blue,(id,type)->type==ShaderType.VERTEX?VERTEX:GREEN).isValid(),"Processed blue native shader must compile");
            draw(target,red);color(target,255,0,0);draw(target,blue);color(target,0,0,255);
            generation.incrementAndGet();check(device.precompilePipeline(red,(id,type)->type==ShaderType.VERTEX?VERTEX:GREEN).isValid(),"A changed processor generation must compile its own stage variants");
            draw(target,red);color(target,0,255,0);
            check(glGetError()==GL_NO_ERROR,"Native program/source registry interoperability must leave no GL errors");
        }finally{
            NativePipelinePrograms.compiler(null);device.clearPipelineCache();live.set(false);ExternalProgramBinding.use(0);glDeleteProgram(owned);target.destroyBuffers();
        }
        return checks;
    }
}
