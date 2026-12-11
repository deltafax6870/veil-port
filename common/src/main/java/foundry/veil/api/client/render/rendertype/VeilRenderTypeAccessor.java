package foundry.veil.api.client.render.rendertype;

import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.impl.client.render.pipeline.ShaderProgramShard;
import net.minecraft.client.renderer.Lightmap;
import foundry.veil.api.client.render.rendertype.VeilRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import foundry.veil.api.client.render.shader.program.ShaderProgramView;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL14C;

import java.util.List;

/**
 * Provides access to the individual shards of a {@link RenderType}.
 *
 * @author Ocelot
 */
public interface VeilRenderTypeAccessor {

    /**
     * @return The Minecraft state deciding what textures should be bound
     */
    VeilRenderState.EmptyTextureStateShard textureState();

    /**
     * @return The Minecraft state deciding what {@link ShaderProgramView} to use
     */
    VeilRenderState.ShaderStateShard shaderState();

    /**
     * @return The state of {@link GL14C#glBlendFuncSeparate(int, int, int, int)}
     */
    VeilRenderState.TransparencyStateShard transparencyState();

    /**
     * @return The state of {@link GL11C#GL_DEPTH_TEST}
     */
    VeilRenderState.DepthTestStateShard depthTestState();

    /**
     * @return The state of {@link GL11C#glCullFace(int)}
     */
    VeilRenderState.CullStateShard cullState();

    /**
     * @return The Minecraft state determining if the {@link Lightmap} should be enabled
     */
    VeilRenderState.LightmapStateShard lightmapState();

    /**
     * @return The Minecraft state determining if the {@link OverlayTexture} should be enabled
     */
    VeilRenderState.OverlayStateShard overlayState();

    /**
     * @return The state of {@link GL11C#glPolygonOffset(float, float)} or {@link RenderSystem#getModelViewStack()}
     */
    VeilRenderState.LayeringStateShard layeringState();

    /**
     * @return The state of what framebuffer to write into
     */
    VeilRenderState.OutputStateShard outputState();

    /**
     * @return The Minecraft state intended to call {@link RenderSystem#setTextureMatrix(Matrix4f)}
     */
    VeilRenderState.TexturingStateShard texturingState();

    /**
     * @return The state of {@link GL11C#glColorMask(boolean, boolean, boolean, boolean)} and {@link GL11C#glDepthMask(boolean)}
     */
    VeilRenderState.WriteMaskStateShard writeMaskState();

    /**
     * @return The state of {@link GL11C#glLineWidth(float)}
     */
    VeilRenderState.LineStateShard lineState();

    /**
     * @return The state of {@link GL11C#glLogicOp(int)}
     */
    VeilRenderState.ColorLogicStateShard colorLogicState();

    /**
     * @return The outline property state
     */
    net.minecraft.client.renderer.rendertype.RenderSetup.OutlineProperty outlineProperty();

    /**
     * @return An immutable view of all states in the render type
     */
    List<VeilRenderState> states();

    /**
     * @return The Veil shader location in this shard or <code>null</code> if not defined or a vanilla shader
     * @since 3.3.0
     */
    default @Nullable Identifier veilShaderId() {
        if (this.shaderState() instanceof ShaderProgramShard shard) {
            return shard.getShader();
        }
        return null;
    }
}
