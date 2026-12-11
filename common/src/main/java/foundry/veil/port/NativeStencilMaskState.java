package foundry.veil.port;
/** The native cache has one write-mask slot, while external GL permits separate face masks. */
public final class NativeStencilMaskState {
    private static boolean refresh;
    private NativeStencilMaskState() { }
    public static void requireRefresh() { refresh=true; }
    public static void refresh(int mask) {
        if(refresh) { com.mojang.blaze3d.systems.RenderSystem.assertOnRenderThread();org.lwjgl.opengl.GL11C.glStencilMask(mask);refresh=false; }
    }
}
