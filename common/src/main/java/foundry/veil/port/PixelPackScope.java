package foundry.veil.port;

import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL15C.glBindBuffer;
import static org.lwjgl.opengl.GL21C.*;

/** Native texture readbacks use tightly packed transfers, independent of inherited pack state. */
public final class PixelPackScope implements AutoCloseable {
    private static final int[] PARAMETERS={GL_PACK_ALIGNMENT,GL_PACK_ROW_LENGTH,GL_PACK_IMAGE_HEIGHT,GL_PACK_SKIP_PIXELS,GL_PACK_SKIP_ROWS,GL_PACK_SKIP_IMAGES,GL_PACK_SWAP_BYTES,GL_PACK_LSB_FIRST};
    private final int[] previous=new int[PARAMETERS.length];
    private final int buffer=glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING);
    private boolean closed;
    private PixelPackScope(){
        for(int i=0;i<PARAMETERS.length;i++){previous[i]=glGetInteger(PARAMETERS[i]);glPixelStorei(PARAMETERS[i],i==0?1:0);}
    }
    public static PixelPackScope open(){return new PixelPackScope();}
    @Override public void close(){
        if(closed)return;closed=true;
        for(int i=0;i<PARAMETERS.length;i++)glPixelStorei(PARAMETERS[i],previous[i]);
        glBindBuffer(GL_PIXEL_PACK_BUFFER,buffer);
    }
}
