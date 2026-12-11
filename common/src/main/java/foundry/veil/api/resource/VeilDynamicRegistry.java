package foundry.veil.api.resource;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceManagerRegistryLoadTask;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * Allows the creation of normal vanilla dynamic registries. They can be created client or server side depending on the use case.
 *
 * @author Ocelot
 * @since 1.0.0
 */
public class VeilDynamicRegistry {

    private static final ThreadLocal<Boolean> LOADING = ThreadLocal.withInitial(() -> false);

    /**
     * Loads the specified registries from the normal registry folder.
     *
     * @param resourceManager The manager for all resources
     * @param registries      The registries to load
     * @param executor        The executor to load all registries on
     * @return All loaded registries and their errors
     */
    @SuppressWarnings("RedundantOperationOnEmptyContainer")
    public static CompletableFuture<Data> loadRegistries(ResourceManager resourceManager, Collection<RegistryDataLoader.RegistryData<?>> registries, Executor executor) {
        Map<ResourceKey<?>, Exception> errors = new ConcurrentHashMap<>();
        List<RegistryLoadTask<?>> loaders = registries.stream()
                .<RegistryLoadTask<?>>map(data -> createLoadTask(data, errors, resourceManager))
                .toList();
        Map<ResourceKey<?>, RegistryOps.RegistryInfo<?>> infos = new java.util.HashMap<>();
        int index = 0;
        for (RegistryDataLoader.RegistryData<?> data : registries) {
            if (infos.put(data.key(), loaders.get(index++).createRegistryInfo()) != null) {
                throw new IllegalArgumentException("Duplicate registry: " + data.key());
            }
        }
        RegistryOps.RegistryInfoLookup context = new RegistryOps.RegistryInfoLookup() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> java.util.Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return java.util.Optional.ofNullable((RegistryOps.RegistryInfo<T>) infos.get(key));
            }
        };
        // Registry decoding now schedules work itself. Scope the loading marker around each
        // actual executor callback so it cannot leak into subsequent reloads after a failure.
        Executor loadingExecutor = command -> executor.execute(() -> {
            boolean previous = LOADING.get();
            LOADING.set(true);
            try {
                command.run();
            } finally {
                LOADING.set(previous);
            }
        });
        CompletableFuture<?>[] completions = loaders.stream()
                .map(loader -> loader.load(context, loadingExecutor))
                .toArray(CompletableFuture<?>[]::new);
        return CompletableFuture.allOf(completions).thenApplyAsync(ignored -> {
            java.util.ArrayList<Registry<?>> loaded = new java.util.ArrayList<>();
            for (RegistryLoadTask<?> loader : loaders) {
                if (loader.freezeRegistry(errors)) {
                    loader.validateRegistry(errors).ifPresent(loaded::add);
                }
            }
            return new Data(new RegistryAccess.ImmutableRegistryAccess(loaded).freeze(), Map.copyOf(errors));
        }, executor);
    }

    private static <T> RegistryLoadTask<T> createLoadTask(RegistryDataLoader.RegistryData<T> data,
            Map<ResourceKey<?>, Exception> errors, ResourceManager resourceManager) {
        return new ResourceManagerRegistryLoadTask<>(data, Lifecycle.stable(), errors, resourceManager, List.of());
    }

    /**
     * Prints all errors from loading registries into a string.
     *
     * @param errors The errors to print
     * @return The errors or <code>null</code> if there were no errors
     */
    public static @Nullable String printErrors(Map<ResourceKey<?>, Exception> errors) {
        if (errors.isEmpty()) {
            return null;
        }

        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        Map<Identifier, Map<Identifier, Exception>> sortedErrors = errors.entrySet().stream().collect(Collectors.groupingBy(entry -> entry.getKey().registry(), Collectors.toMap(entry -> entry.getKey().identifier(), Map.Entry::getValue)));
        sortedErrors.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(registryError -> {
            printWriter.printf("%n> %d Errors in registry %s:", registryError.getValue().size(), registryError.getKey());
            registryError.getValue().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(elementError -> {
                Throwable error = elementError.getValue();
                while (error.getCause() != null) {
                    error = error.getCause();
                }
                printWriter.printf("%n>> Error in element %s: %s", elementError.getKey(), error.getMessage());
            });
        });
        printWriter.flush();
        return stringWriter.toString();
    }

    @ApiStatus.Internal
    public static boolean isLoading() {
        return LOADING.get();
    }

    /**
     * Stored data about loaded dynamic registries.
     *
     * @param registryAccess The created registry access
     * @param errors         Any errors thrown while loading registries
     * @since 1.0.0
     */
    public record Data(RegistryAccess registryAccess, Map<ResourceKey<?>, Exception> errors) {
    }
}
