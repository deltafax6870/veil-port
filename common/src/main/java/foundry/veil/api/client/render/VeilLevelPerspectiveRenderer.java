package foundry.veil.api.client.render;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.compat.FlashbackCompat;
import foundry.veil.api.compat.SodiumCompat;
import foundry.veil.ext.RenderTargetExtension;
import foundry.veil.impl.client.render.perspective.FlashbackAccess;
import foundry.veil.impl.client.render.perspective.IrisPipelineAccess;
import foundry.veil.impl.client.render.perspective.LevelPerspectiveCamera;
import foundry.veil.mixin.perspective.accessor.LevelRendererAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.*;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Renders the level from different perspectives.
 *
 * @author Ocelot
 */
public final class VeilLevelPerspectiveRenderer {

    private static final LevelPerspectiveCamera CAMERA = new LevelPerspectiveCamera();
    private static final Matrix4f TRANSFORM = new Matrix4f();
    private static final AtomicInteger ID = new AtomicInteger();

    private static final CameraMatrices BACKUP_CAMERA_MATRICES = new CameraMatrices();
    private static final Matrix4f BACKUP_PROJECTION = new Matrix4f();
    private static final Vector3f BACKUP_LIGHT0_POSITION = new Vector3f();
    private static final Vector3f BACKUP_LIGHT1_POSITION = new Vector3f();

    private static final Matrix4f BACKUP_FLASHBACK_PROJECTION = new Matrix4f();
    private static final Quaternionf BACKUP_FLASHBACK_CAMERA = new Quaternionf();

    private static boolean renderingPerspective = false;
    private static boolean perspectiveLights;
    public static boolean usesDynamicBuffers(){return !renderingPerspective || perspectiveLights;}

    private VeilLevelPerspectiveRenderer() {
    }

    /**
     * Renders the level from another POV. Automatically prevents circular render references.
     *
     * @param framebuffer       The framebuffer to draw into
     * @param modelView         The base modelview matrix
     * @param projection        The projection matrix
     * @param cameraPosition    The position of the camera
     * @param cameraOrientation The orientation of the camera
     * @param renderDistance    The chunk render distance
     * @param deltaTracker      The delta tracker instance
     * @param drawLights        Whether to draw lights to the scene after
     * @return The full framebuffer including dynamic buffers. This framebuffer is owned by the render system
     */
    public static AdvancedFbo render(AdvancedFbo framebuffer, Matrix4fc modelView, Matrix4fc projection, Vector3dc cameraPosition, Quaternionfc cameraOrientation, float renderDistance, DeltaTracker deltaTracker, boolean drawLights) {
        return render(framebuffer, Minecraft.getInstance().getCameraEntity(), modelView, projection, cameraPosition, cameraOrientation, renderDistance, deltaTracker, drawLights);
    }

    /**
     * Renders the level from another POV. Automatically prevents circular render references.
     *
     * @param framebuffer       The framebuffer to draw into
     * @param cameraEntity      The entity to draw the camera in relation to. If unsure use {@link #render(AdvancedFbo, Matrix4fc, Matrix4fc, Vector3dc, Quaternionfc, float, DeltaTracker, boolean)}
     * @param modelView         The base modelview matrix
     * @param projection        The projection matrix
     * @param cameraPosition    The position of the camera
     * @param cameraOrientation The orientation of the camera
     * @param renderDistance    The chunk render distance
     * @param deltaTracker      The delta tracker instance
     * @param drawLights        Whether to draw lights to the scene after
     * @return The full framebuffer including dynamic buffers. This framebuffer is owned by the render system
     */
    public static AdvancedFbo render(AdvancedFbo framebuffer, @Nullable Entity cameraEntity, Matrix4fc modelView, Matrix4fc projection, Vector3dc cameraPosition, Quaternionfc cameraOrientation, float renderDistance, DeltaTracker deltaTracker, boolean drawLights) {
        if (renderingPerspective) {
            return framebuffer;
        }

        RenderSystem.assertOnRenderThread();
        final Minecraft minecraft=Minecraft.getInstance();
        final GameRenderer gameRenderer=minecraft.gameRenderer;
        final LevelRenderer levelRenderer=minecraft.levelRenderer;
        if(minecraft.level==null)throw new IllegalStateException("Cannot render a secondary view without a client level");
        var bufferSource=minecraft.renderBuffers().bufferSource();bufferSource.endBatch();
        var access=(LevelRendererAccessor)levelRenderer;
        var gameState=gameRenderer.getGameRenderState();
        var gameAccess=(foundry.veil.mixin.perspective.accessor.GameRenderStateAccessor)gameState;
        var previousLevel=access.veil$getLevelState();var previousGameLevel=gameState.levelRenderState;
        var previousSections=access.veil$getVisibleSections();
        var previousFog=RenderSystem.getShaderFog();var previousLights=RenderSystem.getShaderLights();
        var previousGlobals=RenderSystem.getGlobalSettingsUniform();
        var previousTransforms=foundry.veil.port.NativeUniformState.transformBinding();
        var main=minecraft.getMainRenderTarget();var targetAccess=(foundry.veil.port.FramebufferTargetOverride)main;
        var previousTarget=targetAccess.veil$targetOverride();int previousWidth=main.width,previousHeight=main.height;
        var previousColorOverride=RenderSystem.outputColorTextureOverride;var previousDepthOverride=RenderSystem.outputDepthTextureOverride;
        var previousPipeline=IrisPipelineAccess.getPipeline(levelRenderer);
        Object previousLists=SodiumCompat.isLoaded()?SodiumCompat.INSTANCE.getSortedRenderLists():null;
        Object previousTasks=SodiumCompat.isLoaded()?SodiumCompat.INSTANCE.getTaskLists():null;
        var savedMatrices=new CameraMatrices();VeilRenderSystem.renderer().getCameraMatrices().backup(savedMatrices);
        var matrices=RenderSystem.getModelViewStack();
        AdvancedFbo drawFbo=VeilRenderSystem.renderer().getDynamicBufferManger().getDynamicFbo(framebuffer);
        var state=new net.minecraft.client.renderer.state.level.LevelRenderState();
        CAMERA.setup(cameraPosition,cameraEntity,minecraft.level,cameraOrientation,renderDistance);CAMERA.setProjection(projection,modelView);
        float partial=deltaTracker.getGameTimeDeltaPartialTick(false);
        renderingPerspective=true;perspectiveLights=drawLights;ID.incrementAndGet();matrices.pushMatrix();
        try(var projected=foundry.veil.port.NativeProjectionScope.open(projection,com.mojang.blaze3d.ProjectionType.PERSPECTIVE);
            var fog=new net.minecraft.client.renderer.fog.FogRenderer();
            var globals=new net.minecraft.client.renderer.GlobalSettingsUniform()){
            access.veil$setLevelState(state);gameAccess.veil$setLevelState(state);
            access.veil$setVisibleSections(new it.unimi.dsi.fastutil.objects.ObjectArrayList<>());
            targetAccess.veil$targetOverride(drawFbo.toRenderTarget());main.width=drawFbo.getWidth();main.height=drawFbo.getHeight();
            RenderSystem.outputColorTextureOverride=null;RenderSystem.outputDepthTextureOverride=null;
            matrices.identity();
            CAMERA.extractRenderState(state.cameraRenderState,partial);
            var options=gameState.optionsRenderState;
            globals.update(drawFbo.getWidth(),drawFbo.getHeight(),options.glintStrength,minecraft.level.getGameTime(),deltaTracker,
                options.menuBackgroundBlurriness,state.cameraRenderState.pos,options.textureFiltering==net.minecraft.client.TextureFilteringMethod.RGSS);
            if(SodiumCompat.isLoaded()){SodiumCompat.INSTANCE.setSortedRenderLists(null);SodiumCompat.INSTANCE.setTaskList(null);}
            state.cameraRenderState.fogType=CAMERA.getFluidInCamera();
            state.cameraRenderState.fogData=fog.setupFog(CAMERA,java.lang.Math.max(1,(int)renderDistance),deltaTracker,0,minecraft.level);
            fog.updateBuffer(state.cameraRenderState.fogData);
            var terrainFog=fog.getBuffer(net.minecraft.client.renderer.fog.FogRenderer.FogMode.WORLD);RenderSystem.setShaderFog(terrainFog);
            levelRenderer.update(CAMERA);levelRenderer.extractLevel(deltaTracker,CAMERA,partial);
            var view=CAMERA.getViewRotationMatrix(new Matrix4f());
            levelRenderer.renderLevel(com.mojang.blaze3d.resource.GraphicsResourceAllocator.UNPOOLED,deltaTracker,false,state.cameraRenderState,
                view,terrainFog,state.cameraRenderState.fogData.color,true,state.chunkSectionsToRender);
            bufferSource.endBatch();
            if(drawLights){var profiler=net.minecraft.util.profiling.Profiler.get();if(VeilRenderSystem.drawLights(profiler,VeilRenderSystem.getCullingFrustum(),true))VeilRenderSystem.compositeLights(profiler);}
        }finally{
            access.veil$setLevelState(previousLevel);gameAccess.veil$setLevelState(previousGameLevel);access.veil$setVisibleSections(previousSections);
            RenderSystem.setShaderFog(previousFog);RenderSystem.setShaderLights(previousLights);RenderSystem.setGlobalSettingsUniform(previousGlobals);foundry.veil.port.NativeUniformState.restoreTransform(previousTransforms);
            RenderSystem.outputColorTextureOverride=previousColorOverride;RenderSystem.outputDepthTextureOverride=previousDepthOverride;
            targetAccess.veil$targetOverride(previousTarget);main.width=previousWidth;main.height=previousHeight;
            VeilRenderSystem.renderer().getCameraMatrices().restore(savedMatrices);matrices.popMatrix();renderingPerspective=false;perspectiveLights=false;
            IrisPipelineAccess.setPipeline(levelRenderer,previousPipeline);
            if(SodiumCompat.isLoaded()){SodiumCompat.INSTANCE.setSortedRenderLists(previousLists);SodiumCompat.INSTANCE.setTaskList(previousTasks);}
            var mainCamera=gameRenderer.getMainCamera();minecraft.getBlockEntityRenderDispatcher().prepare(mainCamera.position());
            minecraft.getEntityRenderDispatcher().prepare(mainCamera,minecraft.crosshairPickEntity);
            var dispatcher=levelRenderer.getSectionRenderDispatcher();if(dispatcher!=null)dispatcher.setCameraPosition(mainCamera.position());
            AdvancedFbo.unbind();
        }
        return drawFbo;
    }

    /**
     * @return Whether a perspective is being rendered
     */
    public static boolean isRenderingPerspective() {
        return renderingPerspective;
    }

    @ApiStatus.Internal
    public static int getID() {
        return ID.get();
    }
}
