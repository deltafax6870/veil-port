package foundry.veil.mixin.pipeline.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import foundry.veil.api.client.render.texture.SimpleArrayTexture;
import foundry.veil.api.client.render.texture.SimpleCubemapTexture;
import foundry.veil.api.client.render.texture.TextureTypeMetadataSection;
import foundry.veil.api.client.render.texture.VeilPreloadedTexture;
import foundry.veil.api.util.CompositeReloadListener;
import foundry.veil.ext.TextureManagerExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(TextureManager.class)
public abstract class PipelineTextureManagerMixin implements TextureManagerExtension {
    @Shadow @Final private Map<Identifier, AbstractTexture> byPath;
    @Shadow @Final private ResourceManager resourceManager;
    @Shadow public abstract void register(Identifier path, AbstractTexture texture);

    @Inject(method = "getTexture", at = @At("HEAD"), cancellable = true)
    private void veil$extendedTexture(Identifier path, CallbackInfoReturnable<AbstractTexture> cir) {
        if (byPath.containsKey(path)) return;
        var resource = resourceManager.getResource(path);
        if (resource.isEmpty()) return;
        try {
            var metadata = resource.get().metadata().getSection(TextureTypeMetadataSection.TYPE);
            if (metadata.isEmpty() || metadata.get().type() == TextureTypeMetadataSection.TextureType.TEXTURE_2D) return;
            AbstractTexture texture = switch (metadata.get().type()) {
                case TEXTURE_2D_ARRAY -> new SimpleArrayTexture(path);
                case TEXTURE_CUBE_MAP -> new SimpleCubemapTexture(path);
                default -> throw new IllegalStateException("Unexpected extended texture type");
            };
            try { ((VeilPreloadedTexture) texture).load(resourceManager); }
            catch (Throwable failure) { texture.close(); throw failure; }
            register(path, texture);
            cir.setReturnValue(texture);
        } catch (IOException failure) { throw new UncheckedIOException("Could not load extended texture " + path, failure); }
    }

    @WrapMethod(method = "reload")
    private CompletableFuture<Void> veil$reloadExtendedTextures(PreparableReloadListener.SharedState shared,
            Executor prepare, PreparableReloadListener.PreparationBarrier barrier, Executor apply,
            Operation<CompletableFuture<Void>> original) {
        var textures = new ArrayList<VeilPreloadedTexture>();
        byPath.values().forEach(texture -> { if (texture instanceof VeilPreloadedTexture reloadable) textures.add(reloadable); });
        if (textures.isEmpty()) return original.call(shared, prepare, barrier, apply);
        PreparableReloadListener vanilla = (state, taskExecutor, childBarrier, reloadExecutor) ->
                original.call(state, taskExecutor, childBarrier, reloadExecutor);
        PreparableReloadListener extended = (state, taskExecutor, childBarrier, reloadExecutor) -> {
            var pending = textures.stream().map(texture -> texture.preload(state.resourceManager(), taskExecutor))
                    .toArray(CompletableFuture[]::new);
            return CompletableFuture.allOf(pending).thenCompose(childBarrier::wait).thenRunAsync(() -> {
                for (var texture : textures) {
                    try { texture.load(state.resourceManager()); }
                    catch (IOException failure) { throw new UncheckedIOException(failure); }
                }
            }, reloadExecutor);
        };
        return CompositeReloadListener.of(vanilla, extended).reload(shared, prepare, barrier, apply);
    }

    @Override
    public <T extends AbstractTexture & VeilPreloadedTexture> CompletableFuture<?> veil$registerPreloadedTexture(
            Identifier path, T texture, Executor executor) {
        if (byPath.containsKey(path)) return CompletableFuture.completedFuture(null);
        return texture.preload(resourceManager, executor).thenRunAsync(() -> {
            try {texture.load(resourceManager);register(path, texture);}
            catch (IOException failure) {texture.close();throw new UncheckedIOException(failure);}
        }, Minecraft.getInstance());
    }
}
