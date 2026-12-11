package foundry.veil.ext;

import foundry.veil.api.client.render.shader.uniform.UniformView;
import org.jetbrains.annotations.Nullable;

/** Access to active scalar uniforms injected into a native GL program; UBOs remain native. */
public interface ScalarProgramExtension {
    @Nullable UniformView veil$getScalarUniform(String name);
    boolean veil$hasDefaultScalars();
    void veil$invalidateViews();
}
