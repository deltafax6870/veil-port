package foundry.veil.forge.mixin.compat.sodium;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import foundry.veil.forge.compat.sodium.SodiumUniformSnapshots;
import net.caffeinemc.mods.sodium.client.render.chunk.*;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=UniformBufferManager.class,remap=false)
public abstract class UniformBufferManagerMixin implements foundry.veil.forge.ext.SodiumUniformView {
    @Shadow private GpuBufferSlice uniformData;
    @Shadow private boolean hasUpdatedThisFrame;
    @Unique private boolean veil$writing;
    @Unique private ChunkRenderMatrices veil$matrices;
    @Unique private FogParameters veil$fog;
    @Shadow public abstract void prepareFrame();
    @Shadow public abstract void update(ChunkRenderMatrices matrices,FogParameters fog);
    @Override public GpuBufferSlice veil$uniformData(){return uniformData;}
    @Override public boolean veil$updated(){return hasUpdatedThisFrame;}
    @Override public ChunkRenderMatrices veil$matrices(){return veil$matrices;}
    @Override public FogParameters veil$fog(){return veil$fog;}
    @Override public void veil$restore(GpuBufferSlice data,boolean updated,ChunkRenderMatrices matrices,FogParameters fog){
        if(data!=null && data.buffer().isClosed() && matrices!=null){prepareFrame();update(matrices,fog);return;}
        uniformData=data;hasUpdatedThisFrame=updated;veil$matrices=matrices;veil$fog=fog;
    }
    @Inject(method="update",at=@At("HEAD")) private void veil$willWrite(CallbackInfo ci){veil$writing=!hasUpdatedThisFrame;}
    @Inject(method="update",at=@At("TAIL")) private void veil$written(ChunkRenderMatrices matrices,FogParameters fog,CallbackInfo ci){if(veil$writing){
        veil$matrices=new ChunkRenderMatrices(new org.joml.Matrix4f(matrices.projection()),new org.joml.Matrix4f(matrices.modelView()));veil$fog=fog;
        SodiumUniformSnapshots.capture(uniformData,matrices.modelView());}}
}
