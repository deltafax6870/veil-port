package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.fog.FogRenderer;
import foundry.veil.port.NativeUniformState;
import java.nio.ByteBuffer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(FogRenderer.class)
public abstract class FogUniformMixin {
    @Shadow @Final private GpuBuffer emptyBuffer;
    @Unique private NativeUniformState.Fog veil$worldFog=NativeUniformState.NO_FOG;
    @Inject(method="updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V",at=@At("RETURN"))
    private void veil$capture(ByteBuffer buffer,int offset,Vector4f color,float environmentStart,float environmentEnd,float distanceStart,float distanceEnd,float skyEnd,float cloudEnd,CallbackInfo ci){
        veil$worldFog=new NativeUniformState.Fog(new Vector4f(color),environmentStart,environmentEnd,distanceStart,distanceEnd,skyEnd,cloudEnd);
    }
    @Inject(method="getBuffer",at=@At("RETURN"))
    private void veil$bind(FogRenderer.FogMode mode,CallbackInfoReturnable<GpuBufferSlice> cir){
        var slice=cir.getReturnValue();NativeUniformState.fog(slice.buffer(),slice.buffer()==emptyBuffer?NativeUniformState.NO_FOG:veil$worldFog);
    }
}
