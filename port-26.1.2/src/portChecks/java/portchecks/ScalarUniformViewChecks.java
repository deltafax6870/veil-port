package portchecks;

import foundry.veil.impl.client.render.wrapper.VanillaUniformWrapper;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL20C.*;

public final class ScalarUniformViewChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    private static int shader(int type,String source){
        int id=glCreateShader(type);glShaderSource(id,source);glCompileShader(id);
        check(glGetShaderi(id,GL_COMPILE_STATUS)==GL_TRUE,glGetShaderInfoLog(id));return id;
    }
    private static int program(){
        int vertex=shader(GL_VERTEX_SHADER,"#version 150\nin vec3 Position;uniform float Scale;uniform ivec4 Counts;uniform vec4 Tint;uniform mat3 NormalMat;uniform mat4 Transform;out vec4 Color;void main(){gl_Position=Transform*vec4(Position*Scale+NormalMat*vec3(Counts.xyz)*0.001,1);Color=Tint+vec4(float(Counts.w)*0.001);}");
        int fragment=shader(GL_FRAGMENT_SHADER,"#version 150\nin vec4 Color;out vec4 FragColor;void main(){FragColor=Color;}");
        int id=glCreateProgram();glAttachShader(id,vertex);glAttachShader(id,fragment);glLinkProgram(id);glDeleteShader(vertex);glDeleteShader(fragment);
        check(glGetProgrami(id,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(id));return id;
    }
    private static VanillaUniformWrapper view(int program,String name,boolean direct){
        var result=new VanillaUniformWrapper(program,name,direct);result.setLocation(glGetUniformLocation(program,name));
        check(result.getLocation()>=0 && result.getName().equals(name),"Scalar uniform views must retain the linked name/location");return result;
    }
    public static int run(){
        int previous=glGetInteger(GL_CURRENT_PROGRAM),a=program(),b=program();
        try(var stack=MemoryStack.stackPush()){
            for(boolean direct:new boolean[]{false,true}){
                if(direct && !(org.lwjgl.opengl.GL.getCapabilities().OpenGL41 || org.lwjgl.opengl.GL.getCapabilities().GL_ARB_separate_shader_objects))continue;
                glUseProgram(b);
                var scale=view(a,"Scale",direct);scale.set(2.5f);
                check(glGetUniformf(a,scale.getLocation())==2.5f,"Scalar upload must reach its owned shader rather than the current program");
                var counts=view(a,"Counts",direct);counts.setSafe(1,2,3,4);
                var integers=stack.mallocInt(4);glGetUniformiv(a,counts.getLocation(),integers);
                check(integers.get(0)==1 && integers.get(3)==4,"Integer vector uploads must retain all components");
                var tint=view(a,"Tint",direct);tint.set(new float[]{0.1f,0.2f,0.3f,0.4f});
                var floats=stack.mallocFloat(16);glGetUniformfv(a,tint.getLocation(),floats);
                check(Math.abs(floats.get(0)-0.1f)<1e-6 && Math.abs(floats.get(3)-0.4f)<1e-6,"Float-array views must upload the selected vector width");
                var normal=view(a,"NormalMat",direct);normal.set(new org.joml.Matrix3f().scaling(2,3,4));glGetUniformfv(a,normal.getLocation(),floats);
                check(floats.get(0)==2 && floats.get(4)==3 && floats.get(8)==4,"Matrix3 views must retain native column-major storage");
                var transform=view(a,"Transform",direct);transform.set(new org.joml.Matrix4f().translation(5,6,7));glGetUniformfv(a,transform.getLocation(),floats);
                check(floats.get(12)==5 && floats.get(13)==6 && floats.get(14)==7,"Matrix4 views must upload their full transform");
                check(glGetInteger(GL_CURRENT_PROGRAM)==b,"Direct and fallback writes must preserve the caller's program binding");
                scale.close();check(glIsProgram(a),"Closing a borrowed uniform view must not delete its shader owner");
                var absent=new VanillaUniformWrapper(a,"Absent",direct);absent.set(3f);absent.set(new org.joml.Matrix4f());
                check(glGetInteger(GL_CURRENT_PROGRAM)==b,"Inactive uniform locations must leave caller state unchanged");
                try{tint.set(new float[5]);throw new AssertionError("Expected unsupported vector width");}catch(UnsupportedOperationException expected){checks++;}
            }
            check(glGetError()==GL_NO_ERROR,"Scalar uniform views must leave no GL errors");
        } finally{glUseProgram(previous);glDeleteProgram(a);glDeleteProgram(b);}
        return checks;
    }
}
