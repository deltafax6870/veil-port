package foundry.veil.mixin.gpu;
import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import foundry.veil.port.NativeUniformState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GlobalSettingsUniform.class)
public abstract class GlobalUniformMixin {
    @Shadow @Final private GpuBuffer buffer;
    @Inject(method="update",at=@At("RETURN"))
    private void veil$capture(int width,int height,double glint,long time,DeltaTracker tracker,int blur,Vec3 camera,boolean rgss,CallbackInfo ci){NativeUniformState.globals(buffer,width,height,((float)(time%24000L)+tracker.getGameTimeDeltaPartialTick(false))/24000f);}
}
