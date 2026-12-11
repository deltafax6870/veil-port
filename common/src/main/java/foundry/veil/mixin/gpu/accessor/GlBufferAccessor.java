package foundry.veil.mixin.gpu.accessor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.mojang.blaze3d.opengl.GlBuffer", remap = false)
public interface GlBufferAccessor {
    @Accessor("handle") int veil$getHandle();
}
