package foundry.veil.mixin.debug.client;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.buffers.GpuBuffer;
import foundry.veil.api.client.render.ext.VeilDebug;
import foundry.veil.port.NativeBufferHandles;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=RenderSystem.AutoStorageIndexBuffer.class,remap=false)
public abstract class DebugAutoStorageIndexBufferMixin {
    @Shadow private GpuBuffer buffer;
    @Shadow @Final private int vertexStride;
    @Inject(method="ensureStorage",at=@At("TAIL")) private void veil$label(CallbackInfo ci){if(buffer!=null)VeilDebug.get().objectLabel(org.lwjgl.opengl.GL43C.GL_BUFFER,NativeBufferHandles.id(buffer),"Shared element buffer stride "+vertexStride);}
}
