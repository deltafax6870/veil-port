package portchecks;

import com.mojang.serialization.Codec;
import foundry.veil.api.resource.VeilDynamicRegistry;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public final class RegistryLoadChecks {
    private static int checks;
    private static synchronized void check(boolean valid, String message) {
        checks++;
        if (!valid) throw new AssertionError(message);
    }
    private static Identifier id(String name) { return Identifier.fromNamespaceAndPath("veil_check", name); }
    private static void resource(Path root, String name, String json) throws Exception {
        Path file = root.resolve("data/veil_check/veil_check/" + name + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, json);
    }
    private static void textureMetadata() throws Exception {
        var type = foundry.veil.api.client.render.texture.TextureTypeMetadataSection.TYPE;
        for (String name : List.of("2d", "2D", "2d_array", "2D_ARRAY", "cube_map", "CuBe_MaP")) {
            String json = "{\"veil:texture_type\":{\"type\":\"" + name + "\"}}";
            var metadata = ResourceMetadata.fromJsonStream(new java.io.ByteArrayInputStream(json.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            var decoded = metadata.getSection(type).orElseThrow();
            String expected = "TEXTURE_" + name.toUpperCase(Locale.ROOT);
            check(decoded.type().name().equals(expected), "Texture type parsing must preserve supported names and case insensitivity");
            var encoded = type.codec().encodeStart(com.mojang.serialization.JsonOps.INSTANCE, decoded).getOrThrow();
            check(type.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, encoded).getOrThrow().equals(decoded), "Texture metadata must round-trip through its native codec");
        }
        var defaults = type.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString("{}")).getOrThrow();
        check(defaults.type() == foundry.veil.api.client.render.texture.TextureTypeMetadataSection.TextureType.TEXTURE_2D, "Missing type must default to 2d");
        check(type.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString("{\"type\":\"unknown\"}")).error().isPresent(), "Unknown texture types must be rejected");
        check(type.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString("{\"type\":false}")).error().isPresent(), "Invalid texture metadata types must be rejected");
        check(ResourceMetadata.EMPTY.getSection(type).isEmpty(), "Absent metadata sections must remain absent");
    }
    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        textureMetadata();
        Path root = Files.createTempDirectory("veil-registry-check-");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            resource(root, "strings/good", "\"value\"");
            resource(root, "strings/bad", "{invalid-json");
            resource(root, "refs/good", "\"veil_check:good\"");
            resource(root, "strings/explode", "\"explode\"");
            var strings = ResourceKey.<String>createRegistryKey(id("strings"));
            var empty = ResourceKey.<String>createRegistryKey(id("empty"));
            var refs = ResourceKey.<net.minecraft.core.Holder<String>>createRegistryKey(id("refs"));
            Codec<String> codec = Codec.STRING.xmap(value -> {
                check(VeilDynamicRegistry.isLoading(), "Decode callbacks must carry loading scope");
                if ("explode".equals(value)) throw new IllegalArgumentException("Intentional decoder failure");
                return value;
            }, value -> value);
            var descriptors = List.<RegistryDataLoader.RegistryData<?>>of(
                new RegistryDataLoader.RegistryData<>(strings, codec, RegistryValidator.none()),
                new RegistryDataLoader.RegistryData<>(empty, Codec.STRING, RegistryValidator.nonEmpty()),
                new RegistryDataLoader.RegistryData<>(refs, RegistryFixedCodec.create(strings), RegistryValidator.none()));
            var pack = new PathPackResources(new PackLocationInfo("veil-check", Component.literal("Veil checks"), PackSource.BUILT_IN, Optional.empty()), root);
            try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(pack))) {
                var result = VeilDynamicRegistry.loadRegistries(resources, descriptors, executor).get(30, TimeUnit.SECONDS);
                check("value".equals(result.registryAccess().lookupOrThrow(strings).getValue(id("good"))), "Valid entry must survive neighboring parse errors");
                check(result.errors().containsKey(ResourceKey.create(strings, id("bad"))), "Malformed JSON must identify its entry");
                check("value".equals(result.registryAccess().lookupOrThrow(refs).getValue(id("good")).value()), "Cross-registry holder references must resolve before freeze");
                check(result.errors().containsKey(ResourceKey.create(strings, id("explode"))), "Decoder failures must identify their entry");
                check(result.errors().containsKey(empty), "Nonempty registry validation must report empty registry");
                check(result.registryAccess().lookup(empty).isEmpty(), "Invalid registry must not be published");
                check(VeilDynamicRegistry.printErrors(result.errors()).contains("bad"), "Formatted diagnostics must include the failed entry");
                for (int i=0;i<8;i++) check(!executor.submit(VeilDynamicRegistry::isLoading).get(), "Loading scope must be cleared on reused worker threads");
                check(!VeilDynamicRegistry.isLoading(), "Caller thread must remain outside loading scope");
                boolean immutable=false;
                try { result.errors().clear(); } catch (UnsupportedOperationException expected) { immutable=true; }
                check(immutable, "Published diagnostics must be immutable");
                resource(root, "strings/bad", "\"fixed\"");
                resource(root, "strings/explode", "\"repaired\"");
                var reloaded = VeilDynamicRegistry.loadRegistries(resources, descriptors.subList(0,1), executor).get(30, TimeUnit.SECONDS);
                check(reloaded.errors().isEmpty(), "Repaired resource must reload without stale errors");
                check("fixed".equals(reloaded.registryAccess().lookupOrThrow(strings).getValue(id("bad"))), "Reload must publish repaired entry");
                check(VeilDynamicRegistry.printErrors(reloaded.errors())==null, "Successful reload must have no formatted errors");
            }
            System.out.println("Passed " + checks + " native registry loading checks");
        } finally {
            executor.shutdownNow();
            try (var files = Files.walk(root)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
            }
        }
    }
}
