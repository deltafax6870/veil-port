package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.platform.Lighting;
import foundry.veil.port.NativeUniformState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Lighting.class,remap=false)
public abstract class LightingUniformMixin {
    @Shadow @Final private GpuBuffer buffer;
    @Shadow @Final private long paddedSize;
    @Inject(method="updateBuffer",at=@At("RETURN"))
    private void veil$capture(Lighting.Entry entry,Vector3f first,Vector3f second,CallbackInfo ci){NativeUniformState.lights(buffer,entry.ordinal()*paddedSize,first,second);}
}
