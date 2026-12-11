package foundry.veil.mixin.pipeline.client;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.buffers.GpuBuffer;
import foundry.veil.ext.AutoStorageIndexBufferExtension;
import foundry.veil.port.NativeBufferHandles;
import org.spongepowered.asm.mixin.*;
@Mixin(value=RenderSystem.AutoStorageIndexBuffer.class,remap=false)
public abstract class PipelineAutoStorageIndexBufferMixin implements AutoStorageIndexBufferExtension {
    @Shadow private GpuBuffer buffer;
    @Shadow public abstract GpuBuffer getBuffer(int count);
    @Override public void veil$ensureStorage(int count){getBuffer(count);}
    @Override public int veil$getBuffer(){return NativeBufferHandles.id(java.util.Objects.requireNonNull(buffer,"Sequential index allocation has not been created"));}
}
