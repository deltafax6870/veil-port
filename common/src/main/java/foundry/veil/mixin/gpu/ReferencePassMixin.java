package foundry.veil.mixin.gpu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderPass;
import foundry.veil.port.ReferenceTexture;
import foundry.veil.port.ReferencePassWrites;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
@Mixin(value=RenderPass.class,remap=false)
public abstract class ReferencePassMixin implements ReferencePassWrites {
    @Unique private List<ReferenceTexture> veil$writes=List.of();
    @Override public void veil$referenceWrites(List<ReferenceTexture> writes){veil$writes=List.copyOf(writes);}
    @WrapMethod(method="close")
    private void veil$flushReferences(Operation<Void> original){
        var writes=veil$writes;veil$writes=List.of();
        try{original.call();}finally{for(var reference:writes)reference.afterWrite();}
    }
}
