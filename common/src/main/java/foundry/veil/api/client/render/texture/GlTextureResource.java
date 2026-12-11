package foundry.veil.api.client.render.texture;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import foundry.veil.ext.AbstractTextureExtension;
import foundry.veil.port.GlTextureHandle;
import net.minecraft.client.renderer.texture.AbstractTexture;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;

/** Owns extended GL texture targets that the native GPU factory does not allocate. */
public abstract class GlTextureResource extends AbstractTexture implements AbstractTextureExtension {
    private final GlTextureHandle handle;
    private final int target;
    private boolean blur, mipmap, clamp;
    protected GlTextureResource(int target) { this.target=target; this.handle=new GlTextureHandle(target); }
    public final int getId() { return handle.id(); }
    @Override public final int getTextureId() { return getId(); }
    @Override public int getTextureTarget() { return target; }
    public void bind() { handle.bind(); }
    protected final boolean hasTexture() { return handle.allocated(); }
    public final void releaseId() { handle.free(); }
    @Override public void close() { handle.free(); super.close(); }
    public final void setFilter(boolean blur, boolean mipmap) {
        this.blur=blur; this.mipmap=mipmap; applySampler();
    }
    public final void setClamp(boolean clamp) { this.clamp=clamp; applySampler(); }
    private void applySampler() {
        RenderSystem.assertOnRenderThread();
        int binding = target == org.lwjgl.opengl.GL13C.GL_TEXTURE_CUBE_MAP
                ? org.lwjgl.opengl.GL13C.GL_TEXTURE_BINDING_CUBE_MAP : org.lwjgl.opengl.GL30C.GL_TEXTURE_BINDING_2D_ARRAY;
        int previous=glGetInteger(binding);
        try {
            bind();
            glTexParameteri(target,GL_TEXTURE_MIN_FILTER,blur?(mipmap?GL_LINEAR_MIPMAP_LINEAR:GL_LINEAR):(mipmap?GL_NEAREST_MIPMAP_LINEAR:GL_NEAREST));
            glTexParameteri(target,GL_TEXTURE_MAG_FILTER,blur?GL_LINEAR:GL_NEAREST);
            int address=clamp?GL_CLAMP_TO_EDGE:GL_REPEAT;
            glTexParameteri(target,GL_TEXTURE_WRAP_S,address);glTexParameteri(target,GL_TEXTURE_WRAP_T,address);glTexParameteri(target,GL_TEXTURE_WRAP_R,address);
        } finally {glBindTexture(target,previous);}
        AddressMode address=clamp?AddressMode.CLAMP_TO_EDGE:AddressMode.REPEAT;
        FilterMode filter=blur?FilterMode.LINEAR:FilterMode.NEAREST;
        sampler=RenderSystem.getSamplerCache().getSampler(address,address,filter,filter,mipmap);
    }
}
