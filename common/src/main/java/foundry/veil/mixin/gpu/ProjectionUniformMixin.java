package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import foundry.veil.port.NativeUniformState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(ProjectionMatrixBuffer.class)
public abstract class ProjectionUniformMixin {
    @Shadow GpuBuffer buffer;
    @Inject(method="writeBuffer",at=@At("RETURN"))
    private void veil$capture(Matrix4f matrix,CallbackInfoReturnable<com.mojang.blaze3d.buffers.GpuBufferSlice> cir){NativeUniformState.projection(buffer,matrix);}
}
