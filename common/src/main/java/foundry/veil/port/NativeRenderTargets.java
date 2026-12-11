package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import foundry.veil.mixin.gpu.accessor.GpuDeviceAccessor;

/** Uses native texture-view-owned FBO caches rather than inventing a second framebuffer owner. */
public final class NativeRenderTargets {
    private NativeRenderTargets() {}
    public record ClearColor(float red, float green, float blue, float alpha) {
        public ClearColor {
            if (!Float.isFinite(red) || !Float.isFinite(green) || !Float.isFinite(blue) || !Float.isFinite(alpha))
                throw new IllegalArgumentException("Clear colors must be finite");
        }
        public int argb() { return net.minecraft.util.ARGB.colorFromFloat(
                net.minecraft.util.Mth.clamp(alpha, 0, 1), net.minecraft.util.Mth.clamp(red, 0, 1),
                net.minecraft.util.Mth.clamp(green, 0, 1), net.minecraft.util.Mth.clamp(blue, 0, 1)); }
    }
    private static final ClearColor DEFAULT_CLEAR = new ClearColor(1, 1, 1, 0);
    private static final java.util.Map<RenderTarget, ClearColor> CLEAR_COLORS = new java.util.WeakHashMap<>();

    public static void setClearColor(RenderTarget target, float red, float green, float blue, float alpha) {
        RenderSystem.assertOnRenderThread();
        CLEAR_COLORS.put(java.util.Objects.requireNonNull(target), new ClearColor(red, green, blue, alpha));
    }
    public static ClearColor clearColor(RenderTarget target) {
        RenderSystem.assertOnRenderThread();
        return CLEAR_COLORS.getOrDefault(target, DEFAULT_CLEAR);
    }
    public static void clearColorOnly(RenderTarget target) {
        RenderSystem.assertOnRenderThread();
        GpuTexture color = target.getColorTexture();
        if (color == null || color.isClosed()) throw new IllegalStateException("Render target has no live color texture");
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(color, clearColor(target).argb());
    }
    public static void bind(RenderTarget target, boolean viewport) {
        com.mojang.blaze3d.opengl.GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30C.GL_FRAMEBUFFER, framebuffer(target));
        if (viewport) com.mojang.blaze3d.opengl.GlStateManager._viewport(0, 0, target.width, target.height);
    }

    public static int framebuffer(RenderTarget target) {
        RenderSystem.assertOnRenderThread();
        if(target instanceof FramebufferTargetOverride override && override.veil$targetOverride()!=null)return framebuffer(override.veil$targetOverride());
        if(target instanceof ReferenceRenderTarget reference)return reference.framebuffer();
        GpuTexture color=target.getColorTexture();
        if(color==null || color.isClosed()) throw new IllegalStateException("Render target has no live color texture");
        var view=target.getColorTextureView();
        if(view==null || view.isClosed()) throw new IllegalStateException("Render target has no live color view");
        var backend=((GpuDeviceAccessor)RenderSystem.getDevice()).veil$getBackend();
        if(!(backend instanceof GlFramebufferAccess access)) throw new UnsupportedOperationException("Veil framebuffers require an OpenGL backend");
        return access.veil$framebuffer(view,target.getDepthTexture());
    }
    public static int textureId(GpuTexture texture) {
        if(texture.isClosed()) throw new IllegalStateException("Cannot use a closed GPU texture");
        if(!(texture instanceof GlTexture gl)) throw new UnsupportedOperationException("Veil framebuffers require an OpenGL texture");
        return gl.glId();
    }
    public static int colorTexture(RenderTarget target) {
        GpuTexture color=target.getColorTexture();
        if(color==null) throw new IllegalStateException("Render target has no color texture");
        return textureId(color);
    }
    public static int depthTexture(RenderTarget target) {
        GpuTexture depth=target.getDepthTexture();
        return depth==null?0:textureId(depth);
    }
}
