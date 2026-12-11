package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL14C.*;
import static org.lwjgl.opengl.GL20C.*;

/** Nested external program binds restore only the blend overrides they actually own. */
public final class ProgramBlendState {
    private static final class Frame { State saved; }
    private record State(boolean enabled,int srcRgb,int dstRgb,int srcAlpha,int dstAlpha,int equationRgb,int equationAlpha) {
        static State capture(){return new State(glIsEnabled(GL_BLEND),glGetInteger(GL_BLEND_SRC_RGB),glGetInteger(GL_BLEND_DST_RGB),
                glGetInteger(GL_BLEND_SRC_ALPHA),glGetInteger(GL_BLEND_DST_ALPHA),glGetInteger(GL_BLEND_EQUATION_RGB),glGetInteger(GL_BLEND_EQUATION_ALPHA));}
        void restore(){
            if(enabled)GlStateManager._enableBlend();else GlStateManager._disableBlend();
            GlStateManager._blendFuncSeparate(srcRgb,dstRgb,srcAlpha,dstAlpha);glBlendEquationSeparate(equationRgb,equationAlpha);
        }
    }
    private static final ThreadLocal<ArrayDeque<Frame>> FRAMES=ThreadLocal.withInitial(ArrayDeque::new);
    private ProgramBlendState() { }
    public static void begin(){RenderSystem.assertOnRenderThread();FRAMES.get().push(new Frame());}
    public static void save(){
        RenderSystem.assertOnRenderThread();var frames=FRAMES.get();if(frames.isEmpty())frames.push(new Frame());
        var frame=frames.peek();if(frame.saved==null)frame.saved=State.capture();
    }
    public static void restore(){
        RenderSystem.assertOnRenderThread();var frames=FRAMES.get();if(frames.isEmpty())return;
        var frame=frames.pop();if(frame.saved!=null)frame.saved.restore();
        if(frames.isEmpty())FRAMES.remove();
    }
}
