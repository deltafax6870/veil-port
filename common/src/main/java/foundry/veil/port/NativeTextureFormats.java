package foundry.veil.port;

import com.mojang.blaze3d.textures.TextureFormat;
import java.util.*;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL14C.*;
import static org.lwjgl.opengl.GL30C.*;
import static org.lwjgl.opengl.GL31C.*;
import static org.lwjgl.opengl.GL33C.*;

/** Sized storage and transfer descriptions for Veil's native HDR/extended texture views. */
public final class NativeTextureFormats {
    private NativeTextureFormats() { }
    public record Format(String name,int internal,int external,int type,int pixelSize,boolean color,boolean depth,boolean stencil,boolean integer,boolean unsigned) { }
    private static final List<Format> EXTENSIONS;
    private static final Map<String,Format> BY_NAME;
    private static final Map<Integer,Format> BY_GL;
    static {
        var entries=new ArrayList<Format>();
        entries.add(new Format("VEIL_R16F",GL_R16F,GL_RED,GL_HALF_FLOAT,2,true,false,false,false,false));
        entries.add(new Format("VEIL_R32F",GL_R32F,GL_RED,GL_FLOAT,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RG16F",GL_RG16F,GL_RG,GL_HALF_FLOAT,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RG32F",GL_RG32F,GL_RG,GL_FLOAT,8,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB16F",GL_RGB16F,GL_RGB,GL_HALF_FLOAT,6,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB32F",GL_RGB32F,GL_RGB,GL_FLOAT,12,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA16F",GL_RGBA16F,GL_RGBA,GL_HALF_FLOAT,8,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA32F",GL_RGBA32F,GL_RGBA,GL_FLOAT,16,true,false,false,false,false));
        entries.add(new Format("VEIL_R16",GL_R16,GL_RED,GL_UNSIGNED_SHORT,2,true,false,false,false,false));
        entries.add(new Format("VEIL_R8_SNORM",GL_R8_SNORM,GL_RED,GL_BYTE,1,true,false,false,false,false));
        entries.add(new Format("VEIL_R16_SNORM",GL_R16_SNORM,GL_RED,GL_SHORT,2,true,false,false,false,false));
        entries.add(new Format("VEIL_R8I",GL_R8I,GL_RED_INTEGER,GL_BYTE,1,true,false,false,true,false));
        entries.add(new Format("VEIL_R8UI",GL_R8UI,GL_RED_INTEGER,GL_UNSIGNED_BYTE,1,true,false,false,true,true));
        entries.add(new Format("VEIL_R16I",GL_R16I,GL_RED_INTEGER,GL_SHORT,2,true,false,false,true,false));
        entries.add(new Format("VEIL_R16UI",GL_R16UI,GL_RED_INTEGER,GL_UNSIGNED_SHORT,2,true,false,false,true,true));
        entries.add(new Format("VEIL_R32I",GL_R32I,GL_RED_INTEGER,GL_INT,4,true,false,false,true,false));
        entries.add(new Format("VEIL_R32UI",GL_R32UI,GL_RED_INTEGER,GL_UNSIGNED_INT,4,true,false,false,true,true));
        entries.add(new Format("VEIL_RG8",GL_RG8,GL_RG,GL_UNSIGNED_BYTE,2,true,false,false,false,false));
        entries.add(new Format("VEIL_RG16",GL_RG16,GL_RG,GL_UNSIGNED_SHORT,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RG8_SNORM",GL_RG8_SNORM,GL_RG,GL_BYTE,2,true,false,false,false,false));
        entries.add(new Format("VEIL_RG16_SNORM",GL_RG16_SNORM,GL_RG,GL_SHORT,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RG8I",GL_RG8I,GL_RG_INTEGER,GL_BYTE,2,true,false,false,true,false));
        entries.add(new Format("VEIL_RG8UI",GL_RG8UI,GL_RG_INTEGER,GL_UNSIGNED_BYTE,2,true,false,false,true,true));
        entries.add(new Format("VEIL_RG16I",GL_RG16I,GL_RG_INTEGER,GL_SHORT,4,true,false,false,true,false));
        entries.add(new Format("VEIL_RG16UI",GL_RG16UI,GL_RG_INTEGER,GL_UNSIGNED_SHORT,4,true,false,false,true,true));
        entries.add(new Format("VEIL_RG32I",GL_RG32I,GL_RG_INTEGER,GL_INT,8,true,false,false,true,false));
        entries.add(new Format("VEIL_RG32UI",GL_RG32UI,GL_RG_INTEGER,GL_UNSIGNED_INT,8,true,false,false,true,true));
        entries.add(new Format("VEIL_RGB8",GL_RGB8,GL_RGB,GL_UNSIGNED_BYTE,3,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB16",GL_RGB16,GL_RGB,GL_UNSIGNED_SHORT,6,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB8_SNORM",GL_RGB8_SNORM,GL_RGB,GL_BYTE,3,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB16_SNORM",GL_RGB16_SNORM,GL_RGB,GL_SHORT,6,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB8I",GL_RGB8I,GL_RGB_INTEGER,GL_BYTE,3,true,false,false,true,false));
        entries.add(new Format("VEIL_RGB8UI",GL_RGB8UI,GL_RGB_INTEGER,GL_UNSIGNED_BYTE,3,true,false,false,true,true));
        entries.add(new Format("VEIL_RGB16I",GL_RGB16I,GL_RGB_INTEGER,GL_SHORT,6,true,false,false,true,false));
        entries.add(new Format("VEIL_RGB16UI",GL_RGB16UI,GL_RGB_INTEGER,GL_UNSIGNED_SHORT,6,true,false,false,true,true));
        entries.add(new Format("VEIL_RGB32I",GL_RGB32I,GL_RGB_INTEGER,GL_INT,12,true,false,false,true,false));
        entries.add(new Format("VEIL_RGB32UI",GL_RGB32UI,GL_RGB_INTEGER,GL_UNSIGNED_INT,12,true,false,false,true,true));
        entries.add(new Format("VEIL_RGBA16",GL_RGBA16,GL_RGBA,GL_UNSIGNED_SHORT,8,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA8_SNORM",GL_RGBA8_SNORM,GL_RGBA,GL_BYTE,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA16_SNORM",GL_RGBA16_SNORM,GL_RGBA,GL_SHORT,8,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA8I",GL_RGBA8I,GL_RGBA_INTEGER,GL_BYTE,4,true,false,false,true,false));
        entries.add(new Format("VEIL_RGBA8UI",GL_RGBA8UI,GL_RGBA_INTEGER,GL_UNSIGNED_BYTE,4,true,false,false,true,true));
        entries.add(new Format("VEIL_RGBA16I",GL_RGBA16I,GL_RGBA_INTEGER,GL_SHORT,8,true,false,false,true,false));
        entries.add(new Format("VEIL_RGBA16UI",GL_RGBA16UI,GL_RGBA_INTEGER,GL_UNSIGNED_SHORT,8,true,false,false,true,true));
        entries.add(new Format("VEIL_RGBA32I",GL_RGBA32I,GL_RGBA_INTEGER,GL_INT,16,true,false,false,true,false));
        entries.add(new Format("VEIL_RGBA32UI",GL_RGBA32UI,GL_RGBA_INTEGER,GL_UNSIGNED_INT,16,true,false,false,true,true));
        entries.add(new Format("VEIL_R3_G3_B2",GL_R3_G3_B2,GL_RGB,GL_UNSIGNED_BYTE_3_3_2,1,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB4",GL_RGB4,GL_RGB,GL_UNSIGNED_SHORT_5_6_5,2,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB5",GL_RGB5,GL_RGB,GL_UNSIGNED_SHORT_5_6_5,2,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB565",org.lwjgl.opengl.GL41C.GL_RGB565,GL_RGB,GL_UNSIGNED_SHORT_5_6_5,2,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB10",GL_RGB10,GL_RGBA,GL_UNSIGNED_INT_2_10_10_10_REV,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB12",GL_RGB12,GL_RGB,GL_UNSIGNED_SHORT,6,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA2",GL_RGBA2,GL_RGBA,GL_UNSIGNED_BYTE,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA4",GL_RGBA4,GL_RGBA,GL_UNSIGNED_SHORT_4_4_4_4,2,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB5_A1",GL_RGB5_A1,GL_RGBA,GL_UNSIGNED_SHORT_5_5_5_1,2,true,false,false,false,false));
        entries.add(new Format("VEIL_RGBA12",GL_RGBA12,GL_RGBA,GL_UNSIGNED_SHORT,8,true,false,false,false,false));
        entries.add(new Format("VEIL_R11F_G11F_B10F",GL_R11F_G11F_B10F,GL_RGB,GL_UNSIGNED_INT_10F_11F_11F_REV,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB9_E5",GL_RGB9_E5,GL_RGB,GL_UNSIGNED_INT_5_9_9_9_REV,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB10_A2",GL_RGB10_A2,GL_RGBA,GL_UNSIGNED_INT_2_10_10_10_REV,4,true,false,false,false,false));
        entries.add(new Format("VEIL_RGB10_A2UI",GL_RGB10_A2UI,GL_RGBA_INTEGER,GL_UNSIGNED_INT_2_10_10_10_REV,4,true,false,false,true,true));
        entries.add(new Format("VEIL_SRGB8",GL_SRGB8,GL_RGB,GL_UNSIGNED_BYTE,3,true,false,false,false,false));
        entries.add(new Format("VEIL_SRGB8_ALPHA8",GL_SRGB8_ALPHA8,GL_RGBA,GL_UNSIGNED_BYTE,4,true,false,false,false,false));
        entries.add(new Format("VEIL_DEPTH32F",GL_DEPTH_COMPONENT32F,GL_DEPTH_COMPONENT,GL_FLOAT,4,false,true,false,false,false));
        entries.add(new Format("VEIL_DEPTH16",GL_DEPTH_COMPONENT16,GL_DEPTH_COMPONENT,GL_UNSIGNED_SHORT,2,false,true,false,false,false));
        entries.add(new Format("VEIL_DEPTH24",GL_DEPTH_COMPONENT24,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,4,false,true,false,false,false));
        entries.add(new Format("VEIL_DEPTH32_UNORM",GL_DEPTH_COMPONENT32,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,4,false,true,false,false,false));
        EXTENSIONS=List.copyOf(entries);var names=new HashMap<String,Format>();var gl=new HashMap<Integer,Format>();
        for(var value:entries){if(names.put(value.name(),value)!=null || gl.put(value.internal(),value)!=null)throw new ExceptionInInitializerError("Duplicate extended texture format");}
        BY_NAME=Map.copyOf(names);BY_GL=Map.copyOf(gl);
    }
    public static List<Format> extensions(){return EXTENSIONS;}
    public static Format info(TextureFormat format){return format.name().startsWith("VEIL_")?BY_NAME.get(format.name()):null;}
    public static TextureFormat fromGl(int internal){
        return switch(internal){
            case GL_RGBA8 -> TextureFormat.RGBA8;
            case GL_R8 -> TextureFormat.RED8;
            case GL_DEPTH_COMPONENT32 -> TextureFormat.DEPTH32;
            case GL_DEPTH24_STENCIL8 -> TextureFormat.DEPTH24_STENCIL8;
            case GL_DEPTH32F_STENCIL8 -> TextureFormat.DEPTH32_STENCIL8;
            default -> {
                var info=BY_GL.get(internal);
                if(info==null)throw new IllegalArgumentException("Unsupported native texture storage format: 0x"+Integer.toHexString(internal));
                yield TextureFormat.valueOf(info.name());
            }
        };
    }
}
