package foundry.veil.port;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import foundry.veil.api.client.render.ext.VeilDebug;
import foundry.veil.api.client.render.texture.GlTextureResource;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import java.util.*;
/** Texture registration may precede atlas storage allocation; labels follow real storage creation. */
public final class NativeTextureLabels {
    private NativeTextureLabels(){}
    private record Label(String text,int lastId){}
    private static final Map<AbstractTexture,Label> LABELS=Collections.synchronizedMap(new WeakHashMap<>());
    public static void register(AbstractTexture texture,Identifier name){LABELS.put(texture,new Label("Texture "+name,0));if(texture instanceof GlTextureResource raw && RenderSystem.isOnRenderThread())apply(texture,raw.getTextureId());}
    public static void ready(AbstractTexture owner,GpuTexture texture){if(RenderSystem.isOnRenderThread() && !texture.isClosed())apply(owner,NativeRenderTargets.textureId(texture));}
    private static void apply(AbstractTexture texture,int id){var label=LABELS.get(texture);if(label!=null && id!=label.lastId()){VeilDebug.get().objectLabel(org.lwjgl.opengl.GL11C.GL_TEXTURE,id,label.text());LABELS.put(texture,new Label(label.text(),id));}}
}
