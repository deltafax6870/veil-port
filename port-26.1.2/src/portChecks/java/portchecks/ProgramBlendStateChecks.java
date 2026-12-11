package portchecks;
import foundry.veil.port.ProgramBlendState;
import com.mojang.blaze3d.opengl.GlStateManager;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL14C.*;
import static org.lwjgl.opengl.GL20C.*;
final class ProgramBlendStateChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static int run(){
        boolean previous=glIsEnabled(GL_BLEND);
        int sr=glGetInteger(GL_BLEND_SRC_RGB),dr=glGetInteger(GL_BLEND_DST_RGB),sa=glGetInteger(GL_BLEND_SRC_ALPHA),da=glGetInteger(GL_BLEND_DST_ALPHA);
        int er=glGetInteger(GL_BLEND_EQUATION_RGB),ea=glGetInteger(GL_BLEND_EQUATION_ALPHA);
        try {
            GlStateManager._disableBlend();GlStateManager._blendFuncSeparate(GL_ONE,GL_ZERO,GL_ZERO,GL_ONE);glBlendEquationSeparate(GL_FUNC_SUBTRACT,GL_FUNC_REVERSE_SUBTRACT);
            ProgramBlendState.begin();ProgramBlendState.save();
            GlStateManager._enableBlend();GlStateManager._blendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE);glBlendEquationSeparate(GL_FUNC_ADD,GL_FUNC_ADD);
            ProgramBlendState.begin();ProgramBlendState.restore();
            check(glIsEnabled(GL_BLEND) && glGetInteger(GL_BLEND_SRC_RGB)==GL_SRC_ALPHA,"A nested program without blend overrides must not pop its parent's state");
            ProgramBlendState.begin();ProgramBlendState.save();
            GlStateManager._disableBlend();glBlendEquationSeparate(GL_MAX,GL_MIN);
            ProgramBlendState.restore();
            check(glIsEnabled(GL_BLEND) && glGetInteger(GL_BLEND_EQUATION_RGB)==GL_FUNC_ADD,"A nested override must restore the outer shader's blend equation and enable flag");
            ProgramBlendState.restore();
            check(!glIsEnabled(GL_BLEND),"The outer program must restore its caller's enable flag");
            check(glGetInteger(GL_BLEND_SRC_RGB)==GL_ONE && glGetInteger(GL_BLEND_DST_RGB)==GL_ZERO,"The outer program must restore its caller's color factors");
            check(glGetInteger(GL_BLEND_SRC_ALPHA)==GL_ZERO && glGetInteger(GL_BLEND_DST_ALPHA)==GL_ONE,"The outer program must restore its caller's alpha factors");
            check(glGetInteger(GL_BLEND_EQUATION_RGB)==GL_FUNC_SUBTRACT && glGetInteger(GL_BLEND_EQUATION_ALPHA)==GL_FUNC_REVERSE_SUBTRACT,"Cleanup must preserve separate original blend equations instead of forcing additive blending");
            ProgramBlendState.restore();check(!glIsEnabled(GL_BLEND),"Extra cleanup must not manufacture an override");
            check(glGetError()==GL_NO_ERROR,"Nested program cleanup must leave no GL errors");
        } finally {if(previous)GlStateManager._enableBlend();else GlStateManager._disableBlend();GlStateManager._blendFuncSeparate(sr,dr,sa,da);glBlendEquationSeparate(er,ea);}
        return checks;
    }
}
