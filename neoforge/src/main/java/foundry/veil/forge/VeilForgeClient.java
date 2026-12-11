package foundry.veil.forge;

import foundry.veil.Veil;
import foundry.veil.VeilClient;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.forge.event.ForgeVeilRegisterFixedBuffersEvent;
import foundry.veil.forge.event.ForgeVeilRendererAvailableEvent;
import foundry.veil.forge.impl.ForgeRenderTypeStageHandler;
import foundry.veil.impl.VeilReloadListeners;
import foundry.veil.impl.client.imgui.VeilImGuiCompat;
import foundry.veil.impl.client.render.shader.VeilVanillaShaders;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
@Mod(value = Veil.MODID, dist = Dist.CLIENT)
public class VeilForgeClient {

    public VeilForgeClient(IEventBus modEventBus) {
        VeilClient.init();
        ForgeRenderTypeStageHandler.registerStages();

        modEventBus.addListener(VeilForgeClient::registerKeys);
        modEventBus.addListener(VeilForgeClient::registerListeners);
    }

    private static void registerListeners(AddClientReloadListenersEvent event) {
        VeilRenderSystem.init();
        VeilRenderSystem.renderer().registerReloadListeners((name,listener)->event.addListener(Veil.veilPath(name),listener));
        var nativeShaders=net.neoforged.neoforge.client.resources.VanillaClientListeners.SHADERS;
        event.addDependency(net.neoforged.neoforge.client.resources.VanillaClientListeners.TEXTURES,Veil.veilPath("shader_injections"));
        event.addDependency(Veil.veilPath("shader_injections"),Veil.veilPath("shaders"));
        event.addDependency(Veil.veilPath("shaders"),nativeShaders);
        event.addDependency(nativeShaders,Veil.veilPath("framebuffers"));
        event.addDependency(Veil.veilPath("framebuffers"),Veil.veilPath("post"));
        event.addDependency(Veil.veilPath("shaders"),Veil.veilPath("render_types"));
        event.addDependency(Veil.veilPath("post"),Veil.veilPath("renderer"));
        event.addDependency(Veil.veilPath("render_types"),Veil.veilPath("renderer"));
        VeilReloadListeners.registerListeners((type, id, listener) -> event.addListener(Veil.veilPath(id), listener));
        ModLoader.postEvent(new ForgeVeilRendererAvailableEvent(VeilRenderSystem.renderer()));
        ModLoader.postEvent(new ForgeVeilRegisterFixedBuffersEvent(ForgeRenderTypeStageHandler::register));
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        if (Veil.IMGUIMC) {
            event.register(VeilImGuiCompat.EDITOR_KEY);
        }
    }

}
