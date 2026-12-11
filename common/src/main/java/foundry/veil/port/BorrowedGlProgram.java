package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.opengl.Uniform;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import foundry.veil.ext.ScalarProgramExtension;
import java.util.List;

/** Real linked program identity with native metadata, without taking ownership of its GL ID. */
public final class BorrowedGlProgram extends GlProgram {
    private final NativeProgramBinding binding;
    private boolean closed;
    public BorrowedGlProgram(NativeProgramBinding binding,String label){this(binding,label,binding.getProgram());}
    private BorrowedGlProgram(NativeProgramBinding binding,String label,int program){
        super(program,label);this.binding=binding;
        if(!binding.alive() || program==0)throw new IllegalStateException("External shader owner has no linked live program");
    }
    @Override public void setupUniforms(List<RenderPipeline.UniformDescription> uniforms,List<String> samplers){
        super.setupUniforms(uniforms,samplers);
        // External owners bind their own named blocks, including forwarded native slices.
        getUniforms().entrySet().removeIf(entry->entry.getValue() instanceof Uniform.Ubo);
    }
    @Override public int getProgramId(){if(closed || !binding.alive() || binding.getProgram()!=super.getProgramId())throw new IllegalStateException("Borrowed shader program owner is no longer live");return super.getProgramId();}
    public NativeProgramBinding.Scope open(NativeDrawContext context){getProgramId();return java.util.Objects.requireNonNull(binding.open(context),"External shader lifecycle returned no scope");}
    @Override public void close(){
        if(closed)return;closed=true;
        if((Object)this instanceof ScalarProgramExtension extension)extension.veil$invalidateViews();
        try{getUniforms().values().forEach(Uniform::close);getUniforms().clear();}
        finally{binding.released();}
    }
}
