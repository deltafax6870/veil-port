package foundry.veil.port;

import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;

public interface GlFramebufferAccess {
    int veil$framebuffer(GpuTextureView color, GpuTexture depth);
}
