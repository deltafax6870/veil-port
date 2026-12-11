package foundry.veil.port;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Runs a standalone reload through the native shared-state lifecycle. */
public final class ReloadListeners {
    private ReloadListeners() {}

    public static CompletableFuture<Void> reload(PreparableReloadListener listener, ResourceManager resources,
            Executor prepareExecutor, Executor applyExecutor) {
        var shared = new PreparableReloadListener.SharedState(resources);
        try {
            listener.prepareSharedState(shared);
            return listener.reload(shared, prepareExecutor, CompletableFuture::completedFuture, applyExecutor);
        } catch (Throwable failure) {
            return CompletableFuture.failedFuture(failure);
        }
    }
}
