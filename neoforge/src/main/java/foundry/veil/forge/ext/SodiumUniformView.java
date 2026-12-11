package foundry.veil.forge.ext;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
/** Captures the CPU inputs associated with a real arena range for secondary-view restoration. */
public interface SodiumUniformView {
    GpuBufferSlice veil$uniformData();boolean veil$updated();ChunkRenderMatrices veil$matrices();FogParameters veil$fog();
    void veil$restore(GpuBufferSlice data,boolean updated,ChunkRenderMatrices matrices,FogParameters fog);
}
