package foundry.veil.mixin.gpu.accessor;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(value=GpuTextureView.class,remap=false)
public interface TextureViewStorageAccessor {
    @Accessor("texture") GpuTexture veil$storage();
}
