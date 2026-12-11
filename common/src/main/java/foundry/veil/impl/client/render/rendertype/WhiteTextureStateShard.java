package foundry.veil.impl.client.render.rendertype;

import com.mojang.blaze3d.platform.NativeImage;
import foundry.veil.Veil;
import foundry.veil.api.client.render.rendertype.VeilRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.resources.Identifier;
import java.util.List;
import java.util.Optional;

/** Native sampler binding backed by a single owned white texture. */
public final class WhiteTextureStateShard extends VeilRenderState.EmptyTextureStateShard {
    private static final Identifier TEXTURE=Veil.veilPath("special/white.png");
    private static DynamicTexture texture;
    private static void ensureTexture(){
        if(texture==null || texture.getTexture().isClosed()){
            var image=new NativeImage(1,1,false);image.setPixelABGR(0,0,-1);
            texture=new DynamicTexture(()->"Veil white texture",image);
            Minecraft.getInstance().getTextureManager().register(TEXTURE,texture);
        }
    }
    @Override public void apply(RenderSetup.RenderSetupBuilder builder){
        ensureTexture();
        builder.withTexture("Sampler0",TEXTURE,()->{ensureTexture();return texture.getSampler();});
    }
    @Override public List<String> samplers(){return List.of("Sampler0");}
    @Override public Optional<Identifier> cutoutTexture(){return Optional.of(TEXTURE);}
}
