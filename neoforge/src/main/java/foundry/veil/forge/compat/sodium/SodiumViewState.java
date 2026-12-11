package foundry.veil.forge.compat.sodium;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.caffeinemc.mods.sodium.client.render.chunk.occlusion.SectionTree;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
/** Complete borrowed view state; uniform arena storage retains its native owner. */
public record SodiumViewState(SortedRenderLists lists,SectionTree tree,GpuBufferSlice uniforms,boolean updated,ChunkRenderMatrices matrices,FogParameters fog){}
