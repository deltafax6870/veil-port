package portchecks;

@net.neoforged.fml.common.Mod("veil_registry_checks")
public final class RegistryRuntimeMod {
    public RegistryRuntimeMod() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event) -> {
            try {
                RegistryLoadChecks.main(new String[0]);
                java.nio.file.Files.writeString(java.nio.file.Path.of("registry-checks.passed"), "passed");
            } catch (Exception failure) {
                throw new RuntimeException("Native registry component checks failed", failure);
            } finally {
                event.getServer().halt(false);
            }
        });
    }
}
