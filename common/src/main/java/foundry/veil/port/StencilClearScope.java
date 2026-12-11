package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlStateManager;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL20C.*;

/** Full texture clears must not inherit a draw's stencil write masks or scissor clip. */
public final class StencilClearScope implements AutoCloseable {
    private final int front=glGetInteger(GL_STENCIL_WRITEMASK),back=glGetInteger(GL_STENCIL_BACK_WRITEMASK);
    private final boolean scissor=glIsEnabled(GL_SCISSOR_TEST);
    private boolean closed;
    private StencilClearScope(){GlStateManager._stencilMask(-1);GlStateManager._disableScissorTest();}
    public static StencilClearScope open(){com.mojang.blaze3d.systems.RenderSystem.assertOnRenderThread();return new StencilClearScope();}
    @Override public void close(){
        if(closed)return;closed=true;
        GlStateManager._stencilMask(front);
        if(back!=front){glStencilMaskSeparate(GL_BACK,back);NativeStencilMaskState.requireRefresh();}
        if(scissor)GlStateManager._enableScissorTest();else GlStateManager._disableScissorTest();
    }
}
