package foundry.veil.impl.client.render.shader;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderType;
import foundry.veil.port.NativePipelinePrograms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.io.IOException;

/** Veil's world-border source is compiled by the actual native world-border pipeline. */
public final class VeilVanillaShaders {
    private VeilVanillaShaders(){}
    public static String source(RenderPipeline pipeline,ShaderType type,String original){
        if(!NativePipelinePrograms.original(pipeline).getLocation().equals(RenderPipelines.WORLD_BORDER.getLocation()))return original;
        var file=type.idConverter().idToFile(Identifier.withDefaultNamespace("core/worldborder"));
        try(var reader=Minecraft.getInstance().getResourceManager().openAsReader(file)){
            return org.apache.commons.io.IOUtils.toString(reader);
        }catch(IOException failure){throw new IllegalStateException("Cannot load Veil world-border shader: "+file,failure);}
    }
}
