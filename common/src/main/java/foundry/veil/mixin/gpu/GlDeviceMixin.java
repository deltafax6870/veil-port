package foundry.veil.mixin.gpu;

import com.mojang.blaze3d.opengl.DirectStateAccess;
import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import foundry.veil.port.GlFramebufferAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "com.mojang.blaze3d.opengl.GlDevice", remap = false)
public abstract class GlDeviceMixin implements GlFramebufferAccess {
    @Shadow @Final private DirectStateAccess directStateAccess;
    @Override public int veil$framebuffer(GpuTextureView color, GpuTexture depth) {
        return ((GlTextureView) color).getFbo(directStateAccess, depth);
    }
}
