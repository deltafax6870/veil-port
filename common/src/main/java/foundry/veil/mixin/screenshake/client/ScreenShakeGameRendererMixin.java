package foundry.veil.mixin.screenshake.client;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
public abstract class ScreenShakeGameRendererMixin {
    @WrapOperation(method="extractCamera",at=@At(value="INVOKE",target="Lnet/minecraft/client/Camera;extractRenderState(Lnet/minecraft/client/renderer/state/level/CameraRenderState;F)V"))
    private void veil$shake(Camera camera,CameraRenderState state,float partial,Operation<Void> original){
        original.call(camera,state,partial);var offset=new Vector3f(VeilRenderSystem.renderer().getScreenShakeManager().getPosition(partial));
        state.pos=state.pos.add(offset.x,offset.y,offset.z);state.blockPos=net.minecraft.core.BlockPos.containing(state.pos);
        state.orientation.rotateXYZ(offset.x*.1f,offset.y*.1f,offset.z*.1f);
        state.viewRotationMatrix.rotation(new Quaternionf(state.orientation).conjugate());
        state.cullFrustum=new net.minecraft.client.renderer.culling.Frustum(state.viewRotationMatrix,state.projectionMatrix);
        state.cullFrustum.prepare(state.pos.x,state.pos.y,state.pos.z);
    }
    @Inject(method="tick",at=@At("HEAD")) private void veil$tick(CallbackInfo ci){VeilRenderSystem.renderer().getScreenShakeManager().tick();}
}
