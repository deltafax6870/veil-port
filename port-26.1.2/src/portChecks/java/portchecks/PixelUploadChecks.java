package portchecks;

import foundry.veil.port.PixelUnpackScope;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL15C.*;
import static org.lwjgl.opengl.GL21C.*;

final class PixelUploadChecks {
    private static int checks;
    private static void check(boolean valid,String message) { checks++;if(!valid)throw new AssertionError(message); }
    static int run() {
        int[] parameters={GL_UNPACK_ALIGNMENT,GL_UNPACK_ROW_LENGTH,GL_UNPACK_IMAGE_HEIGHT,
            GL_UNPACK_SKIP_PIXELS,GL_UNPACK_SKIP_ROWS,GL_UNPACK_SKIP_IMAGES};
        int[] poisoned={8,13,9,2,3,1};
        int[] saved=new int[parameters.length];
        for(int i=0;i<parameters.length;i++) saved[i]=glGetInteger(parameters[i]);
        int previousBuffer=glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        int previousTexture=glGetInteger(GL_TEXTURE_BINDING_2D);
        int buffer=glGenBuffers(),texture=glGenTextures();
        ByteBuffer image=MemoryUtil.memAlloc(18),read=MemoryUtil.memAlloc(24);
        try {
            for(int i=0;i<18;i++)image.put(i,(byte)(i*7+1));
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER,buffer);glBufferData(GL_PIXEL_UNPACK_BUFFER,4096,GL_STREAM_DRAW);
            for(int i=0;i<parameters.length;i++)glPixelStorei(parameters[i],poisoned[i]);
            glBindTexture(GL_TEXTURE_2D,texture);
            try(var scope=PixelUnpackScope.open()) {
                check(glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING)==0,"CPU uploads must detach a previously bound pixel-unpack buffer");
                check(glGetInteger(GL_UNPACK_ALIGNMENT)==1,"Tightly packed RGB rows require byte alignment");
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,3,2,0,GL_RGB,GL_UNSIGNED_BYTE,image);
            }
            check(glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING)==buffer,"Uploads must restore the caller's pixel-unpack buffer");
            for(int i=0;i<parameters.length;i++)check(glGetInteger(parameters[i])==poisoned[i],"Uploads must restore every unpack layout parameter");
            glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,read);
            for(int pixel=0;pixel<6;pixel++) {
                for(int component=0;component<3;component++)check(read.get(pixel*4+component)==image.get(pixel*3+component),"RGB bytes must survive upload despite poisoned caller state");
                check(Byte.toUnsignedInt(read.get(pixel*4+3))==255,"RGB image uploads must produce opaque alpha");
            }
            try {
                try(var scope=PixelUnpackScope.open()) { throw new IllegalStateException("intentional upload failure"); }
            } catch(IllegalStateException expected) { }
            check(glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING)==buffer,"Failed uploads must restore the caller's buffer");
            for(int i=0;i<parameters.length;i++)check(glGetInteger(parameters[i])==poisoned[i],"Failed uploads must restore layout state");
            try(var outer=PixelUnpackScope.open()) {
                glPixelStorei(GL_UNPACK_ROW_LENGTH,4);
                try(var inner=PixelUnpackScope.open()) {check(glGetInteger(GL_UNPACK_ROW_LENGTH)==0,"Nested uploads must start with tight rows");}
                check(glGetInteger(GL_UNPACK_ROW_LENGTH)==4,"Nested upload must restore its outer row length");
            }
            check(glGetInteger(GL_UNPACK_ROW_LENGTH)==13,"Outer upload must restore the original row length");
            check(glGetError()==GL_NO_ERROR,"Pixel upload checks must not leave GL errors");
        } finally {
            for(int i=0;i<parameters.length;i++)glPixelStorei(parameters[i],saved[i]);
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER,previousBuffer);glBindTexture(GL_TEXTURE_2D,previousTexture);
            glDeleteBuffers(buffer);glDeleteTextures(texture);MemoryUtil.memFree(image);MemoryUtil.memFree(read);
        }
        return checks;
    }
}
