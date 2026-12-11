package foundry.veil.forge.mixinhelper;

import net.caffeinemc.mods.sodium.client.render.chunk.lists.FallbackVisibleChunkCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.storage.SectionStorage;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.minecraft.world.level.Level;

/** Uses Sodium's actual coordinate collector and pending-task heap for an alternate view. */
public final class PerspectiveChunkCollector extends FallbackVisibleChunkCollector {
    public PerspectiveChunkCollector(Viewport viewport,float distance,int frame,SectionStorage sections,RenderRegionManager regions,Level level){
        super(viewport,distance,frame,sections,regions,level);
    }
}
