package foundry.veil.port;

import foundry.veil.api.client.render.shader.program.ProgramHandle;
import java.util.Objects;
import java.util.function.Supplier;

/** Keeps external shader selection separate from native immutable pipeline program ownership. */
public final class ExternalProgramSelection {
    private static Supplier<? extends ProgramHandle> selected=()->null;
    private ExternalProgramSelection() { }
    public static void set(Supplier<? extends ProgramHandle> reference) {selected=Objects.requireNonNull(reference);}
    public static Supplier<? extends ProgramHandle> reference() {return selected;}
    public static ProgramHandle get() {return selected.get();}
    public static void clear() {selected=()->null;}
}
