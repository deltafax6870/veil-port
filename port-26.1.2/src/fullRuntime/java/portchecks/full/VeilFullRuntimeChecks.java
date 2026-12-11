package portchecks.full;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;
@Mod(value="veil_port_checks",dist=Dist.CLIENT)
public final class VeilFullRuntimeChecks {
    private boolean started,worldRequested,buffersEnabled,normalChecked,perspectiveChecked,done;
    private int worldTicks,waitTicks,lastNormalProbe;
    private long initialErrors;
    public VeilFullRuntimeChecks(){
        NeoForge.EVENT_BUS.addListener(this::tick);
        foundry.veil.platform.VeilEventPlatform.INSTANCE.onVeilRenderLevelStage((stage,renderer,buffers,pose,view,projection,tick,delta,camera,frustum)->{
            if(stage==foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_LEVEL && Boolean.getBoolean("veil.port.perspectiveCheck") && normalChecked && worldTicks>200 && !perspectiveChecked && !foundry.veil.api.client.render.VeilLevelPerspectiveRenderer.isRenderingPerspective())verifyPerspective(delta);
            if(stage==foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS && buffersEnabled && worldTicks>90 && !normalChecked && worldTicks-lastNormalProbe>=10){lastNormalProbe=worldTicks;verifyNormals();}
        });
    }
    private void tick(ClientTickEvent.Post event){
        var client=Minecraft.getInstance();
        if(done)return;
        if(worldRequested){checkWorld(client);return;}
        if(started || client.screen==null || client.getOverlay()!=null)return;started=true;
        try{
            if(Boolean.getBoolean("veil.port.packagedCheck") && !VeilRenderSystem.class.getProtectionDomain().getCodeSource().getLocation().toString().contains(".jar"))throw new AssertionError("Packaged verification loaded production classes from an unpackaged directory");
            if(Boolean.getBoolean("veil.port.irisCheck") && (!foundry.veil.Veil.IRIS || !foundry.veil.api.compat.IrisCompat.isLoaded()))throw new AssertionError("Iris compatibility fixture did not load the actual Iris mod");
            if(VeilRenderSystem.renderer()==null)throw new AssertionError("Full Veil renderer was not initialized");
            var shaders=VeilRenderSystem.renderer().getShaderManager().getShaders();
            if(shaders.isEmpty())throw new AssertionError("Full Veil shader resources did not compile");
            var model=foundry.veil.port.NativeModelPreview.bake(net.minecraft.resources.Identifier.parse("veil:models/preview.json"),
                new java.io.StringReader("{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"minecraft:block/stone\"}}"),client.getResourceManager(),client.getAtlasManager());
            if(model.size()!=6)throw new AssertionError("Edited model parent/geometry resolution did not produce six real cube faces");
            for(var quad:model)if(!quad.materialInfo().sprite().contents().name().equals(net.minecraft.resources.Identifier.parse("minecraft:block/stone")))throw new AssertionError("Edited model lost the resolved atlas material");
            System.out.println("Full Veil title-screen and shader reload checks passed: "+shaders.size()+" programs");
            if(Boolean.getBoolean("veil.port.worldCheck")){
                worldRequested=true;initialErrors=foundry.veil.VeilDebugHooks.errorCount();
                client.options.renderDistance().set(2);client.options.simulationDistance().set(5);
                var settings=new net.minecraft.world.level.LevelSettings("Veil isolated validation",net.minecraft.world.level.GameType.CREATIVE,
                    new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.PEACEFUL,false,false),true,net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
                client.createWorldOpenFlows().createFreshLevel("veil-validation-"+System.currentTimeMillis(),settings,
                    new net.minecraft.world.level.levelgen.WorldOptions(12345L,false,false),net.minecraft.world.level.levelgen.presets.WorldPresets::createFlatWorldDimensions,client.screen);
            }else Files.writeString(Path.of("full-checks.passed"),"Full Veil reached title screen with "+shaders.size()+" real shader programs");
        }catch(Exception failure){throw new RuntimeException("Full Veil runtime checks failed",failure);}finally{if(!worldRequested)client.stop();}
    }
    private void checkWorld(Minecraft client){
        if(client.level==null || client.player==null || client.getOverlay()!=null){if(++waitTicks>1800)throw new AssertionError("Isolated integrated world did not finish loading");return;}
        worldTicks++;
        if(worldTicks==60){
            if(client.getSingleplayerServer()==null)throw new AssertionError("World check must use a disposable integrated server");
            if(client.levelRenderer.countRenderedSections()==0)throw new AssertionError("Native world renderer produced no visible terrain sections");
            boolean accepted=VeilRenderSystem.renderer().enableBuffers(foundry.veil.Veil.veilPath("port_validation"),foundry.veil.api.client.render.dynamicbuffer.DynamicBufferType.NORMAL);
            if(foundry.veil.Veil.IRIS){if(accepted || VeilRenderSystem.renderer().getDynamicBufferManger().getActiveBuffers()!=0)throw new AssertionError("Iris fallback unexpectedly enabled advanced buffers");}
            else buffersEnabled=true;
            System.out.println("Isolated native world terrain rendered; testing dynamic buffer transition");
        }
        if(worldTicks>=300){
            done=true;
            try{
                if(!foundry.veil.Veil.IRIS && !normalChecked)throw new AssertionError("Terrain did not produce real normal-buffer pixels");
                if(Boolean.getBoolean("veil.port.perspectiveCheck") && !perspectiveChecked)throw new AssertionError("Secondary native camera check did not complete");
                if(!foundry.veil.Veil.IRIS && (!buffersEnabled || VeilRenderSystem.renderer().getDynamicBufferManger().getActiveBuffers()==0))throw new AssertionError("Dynamic buffer transition was not applied");
                if(foundry.veil.VeilDebugHooks.errorCount()!=initialErrors)throw new AssertionError("Native world rendering emitted OpenGL errors; inspect driver diagnostics");
                if(!Double.isFinite(client.player.getX()) || !Double.isFinite(client.player.getY()) || !Double.isFinite(client.player.getZ()))throw new AssertionError("Player state became non-finite");
                Files.writeString(Path.of("full-checks.passed"),"Full production Veil initialized, rendered terrain and survived dynamic-buffer variants in an isolated integrated world");
                System.out.println(foundry.veil.Veil.IRIS?"Full Veil Iris-present world checks passed; advanced buffers remain disabled by design":"Full Veil isolated world and dynamic-buffer checks passed");
            }catch(java.io.IOException failure){throw new RuntimeException(failure);}finally{client.stop();}
        }
    }

    private void verifyNormals(){
        int texture=VeilRenderSystem.renderer().getDynamicBufferManger().getBufferTexture(foundry.veil.api.client.render.dynamicbuffer.DynamicBufferType.NORMAL);
        int previous=org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL11C.GL_TEXTURE_BINDING_2D);
        try(var pack=foundry.veil.port.PixelPackScope.open()){
            com.mojang.blaze3d.opengl.GlStateManager._bindTexture(texture);
            int width=org.lwjgl.opengl.GL11C.glGetTexLevelParameteri(org.lwjgl.opengl.GL11C.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11C.GL_TEXTURE_WIDTH);
            int height=org.lwjgl.opengl.GL11C.glGetTexLevelParameteri(org.lwjgl.opengl.GL11C.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11C.GL_TEXTURE_HEIGHT);
            var pixels=org.lwjgl.system.MemoryUtil.memAllocFloat(width*height*3);
            try{
                org.lwjgl.opengl.GL11C.glGetTexImage(org.lwjgl.opengl.GL11C.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11C.GL_RGB,org.lwjgl.opengl.GL11C.GL_FLOAT,pixels);
                int populated=0;for(int i=0;i<pixels.capacity();i++)if(Math.abs(pixels.get(i))>.1f)populated++;
                if(populated<64)return;
                normalChecked=true;System.out.println("Verified "+populated+" populated terrain-normal channels from the actual GPU attachment");
            }finally{org.lwjgl.system.MemoryUtil.memFree(pixels);}
        }finally{com.mojang.blaze3d.opengl.GlStateManager._bindTexture(previous);}
    }

    private void verifyPerspective(net.minecraft.client.DeltaTracker delta){
        perspectiveChecked=true;
        var client=Minecraft.getInstance();var main=client.getMainRenderTarget();var camera=client.gameRenderer.getMainCamera();
        var access=(foundry.veil.mixin.perspective.accessor.LevelRendererAccessor)client.levelRenderer;
        var beforeState=access.veil$getLevelState();var beforeSections=access.veil$getVisibleSections();
        var beforeProjection=foundry.veil.port.NativeUniformState.projection();var beforeGlobals=com.mojang.blaze3d.systems.RenderSystem.getGlobalSettingsUniform();
        var beforeTarget=((foundry.veil.port.FramebufferTargetOverride)main).veil$targetOverride();int width=main.width,height=main.height;
        var framebuffer=foundry.veil.api.client.render.framebuffer.AdvancedFbo.withSize(64,64).addColorTextureBuffer().setDepthTextureBuffer().build(true);
        try{
            var position=camera.position();
            foundry.veil.api.client.render.VeilLevelPerspectiveRenderer.render(framebuffer,new org.joml.Matrix4f(),
                new org.joml.Matrix4f().perspective((float)Math.toRadians(70),1,.05f,64),
                new org.joml.Vector3d(position.x+.25,position.y+2,position.z+.25),new org.joml.Quaternionf(camera.rotation()),2,delta,false);
            if(access.veil$getLevelState()!=beforeState || access.veil$getVisibleSections()!=beforeSections || main.width!=width || main.height!=height ||
                ((foundry.veil.port.FramebufferTargetOverride)main).veil$targetOverride()!=beforeTarget ||
                com.mojang.blaze3d.systems.RenderSystem.getGlobalSettingsUniform()!=beforeGlobals ||
                !foundry.veil.port.NativeUniformState.projection().equals(beforeProjection,.00001f))throw new AssertionError("Secondary camera did not restore the primary native scene");
            int previous=org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL11C.GL_TEXTURE_BINDING_2D);
            try(var pack=foundry.veil.port.PixelPackScope.open();var stack=org.lwjgl.system.MemoryStack.stackPush()){
                com.mojang.blaze3d.opengl.GlStateManager._bindTexture(framebuffer.getDepthTextureAttachment().getId());
                var pixels=stack.mallocFloat(64*64);org.lwjgl.opengl.GL11C.glGetTexImage(org.lwjgl.opengl.GL11C.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11C.GL_DEPTH_COMPONENT,org.lwjgl.opengl.GL11C.GL_FLOAT,pixels);
                int geometry=0;for(int n=0;n<pixels.capacity();n++)if(pixels.get(n)<.999f && pixels.get(n)>0)geometry++;
                if(geometry<4)throw new AssertionError("Secondary camera produced no terrain depth: "+geometry);
                System.out.println("Verified secondary camera terrain depth in "+geometry+" pixels and exact primary-scene restoration");
            }finally{com.mojang.blaze3d.opengl.GlStateManager._bindTexture(previous);}
        }finally{framebuffer.free();}
    }

}
