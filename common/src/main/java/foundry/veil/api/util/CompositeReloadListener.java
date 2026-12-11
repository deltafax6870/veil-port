package foundry.veil.api.util;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.jetbrains.annotations.NotNull;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/** Composes listeners while preserving Minecraft's shared preparation barrier. */
public final class CompositeReloadListener implements PreparableReloadListener {
    private final PreparableReloadListener[] listeners;

    private CompositeReloadListener(PreparableReloadListener[] listeners) {
        this.listeners = listeners.clone();
        for (var listener : this.listeners) Objects.requireNonNull(listener);
    }

    public static PreparableReloadListener of(PreparableReloadListener... listeners) {
        if (listeners.length == 1) return Objects.requireNonNull(listeners[0]);
        return new CompositeReloadListener(listeners);
    }

    @Override
    public void prepareSharedState(SharedState currentReload) {
        for (var listener : listeners) listener.prepareSharedState(currentReload);
    }

    @Override
    public @NotNull CompletableFuture<Void> reload(SharedState currentReload, Executor backgroundExecutor,
            PreparationBarrier preparationBarrier, Executor gameExecutor) {
        if (listeners.length == 0) return preparationBarrier.wait(null);
        CompletableFuture<Void> allPrepared = new CompletableFuture<>();
        AtomicInteger remaining = new AtomicInteger(listeners.length);
        CompletableFuture<Void> completed = new CompletableFuture<>();
        AtomicInteger unfinished = new AtomicInteger(listeners.length);
        for (int i=0; i<listeners.length; i++) {
            AtomicBoolean prepared = new AtomicBoolean();
            PreparationBarrier barrier = new PreparationBarrier() {
                @Override public <T> CompletableFuture<T> wait(T result) {
                    if (prepared.compareAndSet(false, true) && remaining.decrementAndGet() == 0) {
                        try {
                            preparationBarrier.wait((Void) null).whenComplete((ignored, failure) -> {
                                if (failure != null) allPrepared.completeExceptionally(failure);
                                else allPrepared.complete(null);
                            });
                        } catch (Throwable failure) {
                            allPrepared.completeExceptionally(failure);
                        }
                    }
                    return allPrepared.thenApply(ignored -> result);
                }
            };
            try {
                listeners[i].reload(currentReload, backgroundExecutor, barrier, gameExecutor)
                        .whenComplete((ignored, failure) -> {
                            if (failure != null) {
                                allPrepared.completeExceptionally(failure);
                                completed.completeExceptionally(failure);
                            } else if (unfinished.decrementAndGet() == 0) {
                                completed.complete(null);
                            }
                        });
            } catch (Throwable failure) {
                allPrepared.completeExceptionally(failure);
                completed.completeExceptionally(failure);
            }
        }
        return completed;
    }

    @Override public @NotNull String getName() {
        return "CompositeListener[" + Arrays.stream(listeners).map(PreparableReloadListener::getName).collect(Collectors.joining(",")) + "]";
    }
}
