package foundry.veil.port;

import java.util.List;
import static org.lwjgl.opengl.GL30C.*;

/** Live attachment descriptions; the framebuffer owner retains all original GL resources. */
public interface FramebufferSource {
    record Attachment(int id,boolean texture,int target,int layer,int internalFormat,int levels) { }
    boolean alive();
    int framebuffer();
    int width();
    int height();
    List<Attachment> colors();
    Attachment depth();
    default boolean stencil(){var depth=depth();return depth!=null && (depth.internalFormat()==GL_DEPTH_STENCIL || depth.internalFormat()==GL_DEPTH24_STENCIL8 || depth.internalFormat()==GL_DEPTH32F_STENCIL8);}
    default int[] drawBuffers(){int[] result=new int[colors().size()];for(int i=0;i<result.length;i++)result[i]=GL_COLOR_ATTACHMENT0+i;return result;}
}
