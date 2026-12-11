package foundry.veil.mixin.pipeline.client;

import foundry.veil.api.client.render.*;
import foundry.veil.api.client.render.framebuffer.*;
import foundry.veil.api.compat.SodiumCompat;
import foundry.veil.ext.LevelRendererExtension;
import foundry.veil.impl.client.render.light.VoxelShadowGrid;
import foundry.veil.port.CustomChunkLayers;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native extraction and framegraph integration; custom meshes own their actual section storage. */
@Mixin(value=LevelRenderer.class,priority=800)
public abstract class PipelineLevelRendererMixin implements LevelRendererExtension {
    @Shadow @Final private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;
    @Shadow @Final private LevelRenderState levelRenderState;
    @Shadow protected abstract PostChain getTransparencyChain();
    @Unique private boolean veil$transparencyRegistered;
    @Inject(method="renderLevel",at=@At("HEAD"))
    private void veil$prepareCamera(CallbackInfo ci){
        var camera=levelRenderState.cameraRenderState;
        VeilRenderSystem.renderer().getCameraMatrices().update(camera.projectionMatrix,camera.viewRotationMatrix,camera.pos.x,camera.pos.y,camera.pos.z);
        boolean transparency=getTransparencyChain()!=null;
        if(transparency==veil$transparencyRegistered)return;
        veil$transparencyRegistered=transparency;var manager=VeilRenderSystem.renderer().getFramebufferManager();
        var renderer=(LevelRenderer)(Object)this;
        if(transparency){
            manager.setFramebuffer(VeilFramebuffers.TRANSLUCENT_TARGET,VeilRenderBridge.wrap(renderer::getTranslucentTarget));
            manager.setFramebuffer(VeilFramebuffers.ITEM_ENTITY_TARGET,VeilRenderBridge.wrap(renderer::getItemEntityTarget));
            manager.setFramebuffer(VeilFramebuffers.PARTICLES_TARGET,VeilRenderBridge.wrap(renderer::getParticlesTarget));
            manager.setFramebuffer(VeilFramebuffers.WEATHER_TARGET,VeilRenderBridge.wrap(renderer::getWeatherTarget));
            manager.setFramebuffer(VeilFramebuffers.CLOUDS_TARGET,VeilRenderBridge.wrap(renderer::getCloudsTarget));
        }else{
            manager.removeFramebuffer(VeilFramebuffers.TRANSLUCENT_TARGET);manager.removeFramebuffer(VeilFramebuffers.ITEM_ENTITY_TARGET);
            manager.removeFramebuffer(VeilFramebuffers.PARTICLES_TARGET);manager.removeFramebuffer(VeilFramebuffers.WEATHER_TARGET);manager.removeFramebuffer(VeilFramebuffers.CLOUDS_TARGET);
        }
    }
    @Inject(method="renderLevel",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/state/level/LevelRenderState;reset()V"))
    private void veil$finishLighting(CallbackInfo ci){
        if(VeilLevelPerspectiveRenderer.isRenderingPerspective())return;
        var profiler=net.minecraft.util.profiling.Profiler.get();
        if(VeilRenderSystem.drawLights(profiler,VeilRenderSystem.getCullingFrustum(),true))VeilRenderSystem.compositeLights(profiler);
    }
    @Inject(method="blockChanged",at=@At("TAIL"))
    private void veil$shadowBlockChanged(BlockGetter level,BlockPos pos,BlockState before,BlockState after,int flags,CallbackInfo ci){VoxelShadowGrid.markBlockDirty(pos);}
    @Inject(method="setLevel",at=@At("HEAD"))
    private void veil$clearLevel(ClientLevel level,CallbackInfo ci){VeilRenderSystem.clearLevel();}
    @Override public CullFrustum veil$getCullFrustum(){return VeilRenderBridge.create(levelRenderState.cameraRenderState.cullFrustum);}
    @Override public void veil$drawBlockLayer(RenderType type,double x,double y,double z,Matrix4fc view,Matrix4fc projection){CustomChunkLayers.draw(type,visibleSections,x,y,z,view,projection);}
    @Override public void veil$markChunksDirty(){
        if(SodiumCompat.INSTANCE!=null)SodiumCompat.INSTANCE.markChunksDirty();
        else for(var section:visibleSections)section.setDirty(false);
    }
}
