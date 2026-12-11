package foundry.veil.forge.platform;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import foundry.veil.api.client.render.MatrixStack;
import foundry.veil.api.client.render.VeilRenderBridge;
import foundry.veil.api.event.*;
import foundry.veil.forge.event.*;
import foundry.veil.platform.VeilEventPlatform;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.Map;

@SuppressWarnings({"Convert2MethodRef", "RedundantCast"})
@ApiStatus.Internal
public class NeoForgeVeilEventPlatform implements VeilEventPlatform {

    private IEventBus getModBus() {
        ModContainer container = ModLoadingContext.get().getActiveContainer();
        if (container.getEventBus() == null) {
            throw new IllegalStateException("Veil platform events must be registered from mod constructor");
        }
        return container.getEventBus();
    }

    @Override
    public void onFreeNativeResources(FreeNativeResourcesEvent event) {
        NeoForge.EVENT_BUS.<ForgeFreeNativeResourcesEvent>addListener(forgeEvent -> event.onFree());
    }

    @Override
    public void onVeilAddShaderProcessors(VeilAddShaderPreProcessorsEvent event) {
        this.getModBus().<ForgeVeilAddShaderProcessorsEvent>addListener(forgeEvent -> event.onRegisterShaderPreProcessors(forgeEvent.getResourceProvider(), forgeEvent));
    }

    @Override
    public void preVeilPostProcessing(VeilPostProcessingEvent.Pre event) {
        NeoForge.EVENT_BUS.<ForgeVeilPostProcessingEvent.Pre>addListener(forgeEvent -> event.preVeilPostProcessing(forgeEvent.getName(), forgeEvent.getPipeline(), forgeEvent.getContext()));
    }

    @Override
    public void postVeilPostProcessing(VeilPostProcessingEvent.Post event) {
        NeoForge.EVENT_BUS.<ForgeVeilPostProcessingEvent.Post>addListener(forgeEvent -> event.postVeilPostProcessing(forgeEvent.getName(), forgeEvent.getPipeline(), forgeEvent.getContext()));
    }

    // This is needed for types to line up
    @Override
    public void onVeilRegisterBlockLayers(VeilRegisterBlockLayersEvent event) {
        this.getModBus().<ForgeVeilRegisterBlockLayersEvent>addListener(forgeEvent -> event.onRegisterBlockLayers((VeilRegisterBlockLayersEvent.Registry) forgeEvent));
    }

    @Override
    public void onVeilRegisterFixedBuffers(VeilRegisterFixedBuffersEvent event) {
        this.getModBus().<ForgeVeilRegisterFixedBuffersEvent>addListener(forgeEvent -> event.onRegisterFixedBuffers(forgeEvent::register));
    }

    @Override
    public void onVeilRegisterGlobalControllers(VeilRegisterGlobalControllersEvent event) {
        this.getModBus().<ForgeVeilRegisterGlobalControllersEvent>addListener(forgeEvent -> event.onRegisterGlobalControllers((VeilRegisterGlobalControllersEvent.Registry) forgeEvent));
    }

    @Override
    public void onVeilRegisterInspectors(VeilRegisterInspectorsEvent event) {
        this.getModBus().<ForgeVeilRegisterInspectorsEvent>addListener(forgeEvent -> event.onRegisterInspectors((VeilRegisterInspectorsEvent.Registry) forgeEvent));
    }

    @Override
    public void onVeilRendererAvailable(VeilRendererAvailableEvent event) {
        this.getModBus().<ForgeVeilRendererAvailableEvent>addListener(forgeEvent -> event.onVeilRendererAvailable(forgeEvent.getRenderer()));
    }

    @Override
    public void onVeilRenderLevelStage(VeilRenderLevelStageEvent event){
        listenStages(net.neoforged.bus.api.EventPriority.NORMAL,forgeEvent->{
            var state=forgeEvent.getLevelRenderState();var cameraState=state.cameraRenderState;
            for(var stage:getVeilStages(forgeEvent))event.onRenderLevelStage(stage,forgeEvent.getLevelRenderer(),
                Minecraft.getInstance().renderBuffers().bufferSource(),VeilRenderBridge.create(forgeEvent.getPoseStack()),
                forgeEvent.getModelViewMatrix(),cameraState.projectionMatrix,(int)state.gameTime,
                Minecraft.getInstance().getDeltaTracker(),Minecraft.getInstance().gameRenderer.getMainCamera(),cameraState.cullFrustum);
        });
    }

    @Override
    public void onVeilShaderCompile(VeilShaderCompileEvent event) {
        this.getModBus().<ForgeVeilShaderCompileEvent>addListener(forgeEvent -> event.onVeilCompileShaders(forgeEvent.getShaderManager(), forgeEvent.getUpdatedPrograms()));
    }

    @Override
    public void onVeilDynamicBuffersChanged(VeilDynamicBuffersChangedEvent event) {
        this.getModBus().<ForgeVeilDynamicBuffersChangedEvent>addListener(forgeEvent -> event.onVeilDynamicBuffersChanged(forgeEvent.getChange()));
    }

    public static void listenStages(net.neoforged.bus.api.EventPriority priority,java.util.function.Consumer<RenderLevelStageEvent> listener){
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterSky.class,listener::accept);
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterOpaqueBlocks.class,listener::accept);
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterOpaqueFeatures.class,listener::accept);
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterTranslucentFeatures.class,listener::accept);
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterTranslucentBlocks.class,listener::accept);
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterTranslucentParticles.class,listener::accept);
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterWeather.class,listener::accept);
        NeoForge.EVENT_BUS.addListener(priority,RenderLevelStageEvent.AfterLevel.class,listener::accept);
    }

    /** Native rendering groups solid/cutout and entity/block-entity work into shared passes. */
    public static java.util.List<VeilRenderLevelStageEvent.Stage> getVeilStages(RenderLevelStageEvent event){
        if(event instanceof RenderLevelStageEvent.AfterSky)return java.util.List.of(VeilRenderLevelStageEvent.Stage.AFTER_SKY);
        if(event instanceof RenderLevelStageEvent.AfterOpaqueBlocks)return java.util.List.of(VeilRenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS,VeilRenderLevelStageEvent.Stage.AFTER_CUTOUT_MIPPED_BLOCKS,VeilRenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS);
        if(event instanceof RenderLevelStageEvent.AfterOpaqueFeatures)return java.util.List.of(VeilRenderLevelStageEvent.Stage.AFTER_ENTITIES,VeilRenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES);
        if(event instanceof RenderLevelStageEvent.AfterTranslucentBlocks)return java.util.List.of(VeilRenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS,VeilRenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS);
        if(event instanceof RenderLevelStageEvent.AfterTranslucentParticles)return java.util.List.of(VeilRenderLevelStageEvent.Stage.AFTER_PARTICLES);
        if(event instanceof RenderLevelStageEvent.AfterWeather)return java.util.List.of(VeilRenderLevelStageEvent.Stage.AFTER_WEATHER);
        if(event instanceof RenderLevelStageEvent.AfterLevel)return java.util.List.of(VeilRenderLevelStageEvent.Stage.AFTER_LEVEL);
        return java.util.List.of();
    }
}
