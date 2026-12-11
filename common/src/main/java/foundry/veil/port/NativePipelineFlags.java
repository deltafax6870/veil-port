package foundry.veil.port;

import com.mojang.blaze3d.opengl.GlStateManager;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL14C.*;
import static org.lwjgl.opengl.GL20C.*;

/** Saves fixed-function state while native pipeline setup is borrowed for an external VAO. */
public final class NativePipelineFlags {
    private final float lineWidth=glGetFloat(GL_LINE_WIDTH);
    private final boolean logic=glIsEnabled(GL_COLOR_LOGIC_OP),dither=glIsEnabled(GL_DITHER),lineSmooth=glIsEnabled(GL_LINE_SMOOTH),multisample=glIsEnabled(org.lwjgl.opengl.GL13C.GL_MULTISAMPLE),clamp=glIsEnabled(org.lwjgl.opengl.GL32C.GL_DEPTH_CLAMP),seamless=glIsEnabled(org.lwjgl.opengl.GL32C.GL_TEXTURE_CUBE_MAP_SEAMLESS);
    private final int logicOp=glGetInteger(GL_LOGIC_OP_MODE);
    private final boolean tessellation=org.lwjgl.opengl.GL.getCapabilities().OpenGL40 || org.lwjgl.opengl.GL.getCapabilities().GL_ARB_tessellation_shader;
    private final int patchVertices=tessellation?glGetInteger(org.lwjgl.opengl.GL40C.GL_PATCH_VERTICES):0;
    private final boolean depth=glIsEnabled(GL_DEPTH_TEST),blend=glIsEnabled(GL_BLEND),cull=glIsEnabled(GL_CULL_FACE);
    private final boolean scissor=glIsEnabled(GL_SCISSOR_TEST),offset=glIsEnabled(GL_POLYGON_OFFSET_FILL),stencil=glIsEnabled(GL_STENCIL_TEST);
    private final boolean depthWrite=glGetBoolean(GL_DEPTH_WRITEMASK);
    private final int depthFunc=glGetInteger(GL_DEPTH_FUNC),cullFace=glGetInteger(GL_CULL_FACE_MODE);
    private final int srcRgb=glGetInteger(GL_BLEND_SRC_RGB),dstRgb=glGetInteger(GL_BLEND_DST_RGB);
    private final int srcAlpha=glGetInteger(GL_BLEND_SRC_ALPHA),dstAlpha=glGetInteger(GL_BLEND_DST_ALPHA);
    private final int equationRgb=glGetInteger(GL_BLEND_EQUATION_RGB),equationAlpha=glGetInteger(GL_BLEND_EQUATION_ALPHA);
    private final float offsetFactor=glGetFloat(GL_POLYGON_OFFSET_FACTOR),offsetUnits=glGetFloat(GL_POLYGON_OFFSET_UNITS);
    private final int[] scissorBox=new int[4],polygonMode=new int[2];
    private final byte[] colorMask=new byte[4];
    private final int stencilFunc=glGetInteger(GL_STENCIL_FUNC),stencilRef=glGetInteger(GL_STENCIL_REF),stencilRead=glGetInteger(GL_STENCIL_VALUE_MASK);
    private final int backFunc=glGetInteger(GL_STENCIL_BACK_FUNC),backRef=glGetInteger(GL_STENCIL_BACK_REF),backRead=glGetInteger(GL_STENCIL_BACK_VALUE_MASK);
    private final int stencilFail=glGetInteger(GL_STENCIL_FAIL),depthFail=glGetInteger(GL_STENCIL_PASS_DEPTH_FAIL),pass=glGetInteger(GL_STENCIL_PASS_DEPTH_PASS);
    private final int backFail=glGetInteger(GL_STENCIL_BACK_FAIL),backDepthFail=glGetInteger(GL_STENCIL_BACK_PASS_DEPTH_FAIL),backPass=glGetInteger(GL_STENCIL_BACK_PASS_DEPTH_PASS);
    private final int stencilWrite=glGetInteger(GL_STENCIL_WRITEMASK),backWrite=glGetInteger(GL_STENCIL_BACK_WRITEMASK);
    public NativePipelineFlags() {
        glGetIntegerv(GL_SCISSOR_BOX,scissorBox);glGetIntegerv(GL_POLYGON_MODE,polygonMode);try(var stack=org.lwjgl.system.MemoryStack.stackPush()) {
            var bytes=stack.malloc(4);glGetBooleanv(GL_COLOR_WRITEMASK,bytes);bytes.get(colorMask);
        }
    }
    private static void restore(int flag,boolean enabled){if(enabled)glEnable(flag);else glDisable(flag);}
    public void restore() {
        glLineWidth(lineWidth);glLogicOp(logicOp);restore(GL_COLOR_LOGIC_OP,logic);restore(GL_DITHER,dither);restore(GL_LINE_SMOOTH,lineSmooth);
        restore(org.lwjgl.opengl.GL13C.GL_MULTISAMPLE,multisample);restore(org.lwjgl.opengl.GL32C.GL_DEPTH_CLAMP,clamp);restore(org.lwjgl.opengl.GL32C.GL_TEXTURE_CUBE_MAP_SEAMLESS,seamless);
        if(tessellation)org.lwjgl.opengl.GL40C.glPatchParameteri(org.lwjgl.opengl.GL40C.GL_PATCH_VERTICES,patchVertices);
        if(depth)GlStateManager._enableDepthTest();else GlStateManager._disableDepthTest();
        GlStateManager._depthFunc(depthFunc);GlStateManager._depthMask(depthWrite);
        if(blend)GlStateManager._enableBlend();else GlStateManager._disableBlend();
        GlStateManager._blendFuncSeparate(srcRgb,dstRgb,srcAlpha,dstAlpha);glBlendEquationSeparate(equationRgb,equationAlpha);
        if(cull)GlStateManager._enableCull();else GlStateManager._disableCull();glCullFace(cullFace);
        if(scissor)GlStateManager._enableScissorTest();else GlStateManager._disableScissorTest();
        GlStateManager._scissorBox(scissorBox[0],scissorBox[1],scissorBox[2],scissorBox[3]);
        GlStateManager._polygonOffset(offsetFactor,offsetUnits);
        if(offset)GlStateManager._enablePolygonOffset();else GlStateManager._disablePolygonOffset();
        GlStateManager._polygonMode(GL_FRONT_AND_BACK,polygonMode[0]);
        int mask=0;for(int i=0;i<4;i++)if(colorMask[i]!=0)mask|=1<<i;GlStateManager._colorMask(mask);
        if(stencil)GlStateManager._enableStencilTest();else GlStateManager._disableStencilTest();
        GlStateManager._stencilFuncFront(stencilFunc,stencilRef,stencilRead);GlStateManager._stencilFuncBack(backFunc,backRef,backRead);
        GlStateManager._stencilOpFront(stencilFail,depthFail,pass);GlStateManager._stencilOpBack(backFail,backDepthFail,backPass);
        GlStateManager._stencilMask(stencilWrite);
        if(backWrite!=stencilWrite) {
            glStencilMaskSeparate(GL_BACK,backWrite);
            NativeStencilMaskState.requireRefresh();
        }
    }
}
