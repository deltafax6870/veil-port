package foundry.veil.mixin.dynamicbuffer.client;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(value=LevelRenderer.class,priority=200)
public abstract class DynamicBufferLevelRendererMixin {
    @WrapMethod(method="renderLevel")
    private void veil$worldTargets(GraphicsResourceAllocator allocator,DeltaTracker delta,boolean outline,CameraRenderState camera,Matrix4fc view,GpuBufferSlice fog,Vector4f color,boolean sky,ChunkSectionsToRender chunks,Operation<Void> original){
        var manager=VeilRenderSystem.renderer().getDynamicBufferManger();boolean previous=manager.isEnabled();manager.setEnabled(foundry.veil.api.client.render.VeilLevelPerspectiveRenderer.usesDynamicBuffers());
        try{original.call(allocator,delta,outline,camera,view,fog,color,sky,chunks);}finally{manager.setEnabled(previous);}
    }
}
