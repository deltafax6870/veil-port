package foundry.veil.api.client.render.rendertype;

/** OpenGL logical pixel operations retained by Veil's render-type configuration. */
public enum ColorLogicOp {
    CLEAR(org.lwjgl.opengl.GL11C.GL_CLEAR),
    AND(org.lwjgl.opengl.GL11C.GL_AND),
    AND_REVERSE(org.lwjgl.opengl.GL11C.GL_AND_REVERSE),
    COPY(org.lwjgl.opengl.GL11C.GL_COPY),
    AND_INVERTED(org.lwjgl.opengl.GL11C.GL_AND_INVERTED),
    NOOP(org.lwjgl.opengl.GL11C.GL_NOOP),
    XOR(org.lwjgl.opengl.GL11C.GL_XOR),
    OR(org.lwjgl.opengl.GL11C.GL_OR),
    NOR(org.lwjgl.opengl.GL11C.GL_NOR),
    EQUIV(org.lwjgl.opengl.GL11C.GL_EQUIV),
    INVERT(org.lwjgl.opengl.GL11C.GL_INVERT),
    OR_REVERSE(org.lwjgl.opengl.GL11C.GL_OR_REVERSE),
    COPY_INVERTED(org.lwjgl.opengl.GL11C.GL_COPY_INVERTED),
    OR_INVERTED(org.lwjgl.opengl.GL11C.GL_OR_INVERTED),
    NAND(org.lwjgl.opengl.GL11C.GL_NAND),
    SET(org.lwjgl.opengl.GL11C.GL_SET);
    public final int value;
    ColorLogicOp(int value){this.value=value;}
}
