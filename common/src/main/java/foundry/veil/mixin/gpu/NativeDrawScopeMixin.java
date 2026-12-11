package foundry.veil.mixin.gpu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.MeshData;
import foundry.veil.port.NativeDrawStates;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(RenderType.class)
public abstract class NativeDrawScopeMixin {
    @WrapMethod(method="draw") private void veil$typedDraw(MeshData mesh,Operation<Void> original){
        try(var scope=NativeDrawStates.enter((RenderType)(Object)this)){original.call(mesh);}
    }
}
