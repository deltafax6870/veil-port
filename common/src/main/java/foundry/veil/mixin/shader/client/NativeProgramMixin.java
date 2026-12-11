package foundry.veil.mixin.shader.client;

import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.ext.ScalarProgramExtension;
import foundry.veil.api.client.render.shader.uniform.UniformView;
import foundry.veil.impl.client.render.wrapper.VanillaUniformWrapper;
import java.util.HashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=GlProgram.class,priority=800,remap=false)
public abstract class NativeProgramMixin implements ScalarProgramExtension {
    @Unique private boolean veil$closed;
    @Unique private boolean veil$defaultScalars;
    @Unique private final Map<String,VanillaUniformWrapper> veil$scalars=new HashMap<>();
    @Override public UniformView veil$getScalarUniform(String name) {
        RenderSystem.assertOnRenderThread();
        if(veil$closed)throw new IllegalStateException("Cannot access a closed shader program");
        var view=veil$scalars.computeIfAbsent(name,key->{
            int program=((GlProgram)(Object)this).getProgramId();
            var uniform=new VanillaUniformWrapper(program,key,org.lwjgl.opengl.GL.getCapabilities().OpenGL41 || org.lwjgl.opengl.GL.getCapabilities().GL_ARB_separate_shader_objects,()->!veil$closed && ((GlProgram)(Object)this).getProgramId()==program);
            uniform.setLocation(org.lwjgl.opengl.GL20C.glGetUniformLocation(program,key));
            return uniform;
        });
        return view.getLocation()==-1?null:view;
    }
    @Override public boolean veil$hasDefaultScalars(){return veil$defaultScalars;}
    @Inject(method="setupUniforms",at=@At("RETURN"))
    private void veil$findDefaults(java.util.List<com.mojang.blaze3d.pipeline.RenderPipeline.UniformDescription> uniforms,java.util.List<String> samplers,CallbackInfo ci){
        int program=((GlProgram)(Object)this).getProgramId();
        int count=org.lwjgl.opengl.GL20C.glGetProgrami(program,org.lwjgl.opengl.GL20C.GL_ACTIVE_UNIFORMS);
        try(var stack=org.lwjgl.system.MemoryStack.stackPush()){
            var size=stack.mallocInt(1);var type=stack.mallocInt(1);
            for(int i=0;i<count;i++){
                String name=org.lwjgl.opengl.GL20C.glGetActiveUniform(program,i,size,type);
                if(foundry.veil.port.ProgramDefaultUniforms.known(name) && org.lwjgl.opengl.GL20C.glGetUniformLocation(program,name)>=0){veil$defaultScalars=true;break;}
            }
        }
    }
    @Override public void veil$invalidateViews(){veil$closed=true;veil$scalars.clear();}
    @Inject(method="close",at=@At("HEAD"))
    private void veil$releaseViews(CallbackInfo ci) {veil$invalidateViews();}
}
