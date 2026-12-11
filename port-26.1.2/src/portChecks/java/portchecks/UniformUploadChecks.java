package portchecks;

import foundry.veil.port.UniformProgramScope;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL20C.*;

public final class UniformUploadChecks {
    private static int checks;
    private static void check(boolean pass,String message) {checks++;if(!pass)throw new AssertionError(message);}
    private static int shader(int type,String source) {
        int shader=glCreateShader(type);glShaderSource(shader,source);glCompileShader(shader);
        check(glGetShaderi(shader,GL_COMPILE_STATUS)==GL_TRUE,glGetShaderInfoLog(shader));return shader;
    }
    private static int program() {
        int vertex=shader(GL_VERTEX_SHADER,"#version 150 core\nin vec3 Position; uniform float TestValue; void main(){gl_Position=vec4(Position*TestValue,1.0);}");
        int fragment=shader(GL_FRAGMENT_SHADER,"#version 150 core\nout vec4 Color; void main(){Color=vec4(1.0);}");
        int program=glCreateProgram();glAttachShader(program,vertex);glAttachShader(program,fragment);glLinkProgram(program);
        glDeleteShader(vertex);glDeleteShader(fragment);
        check(glGetProgrami(program,GL_LINK_STATUS)==GL_TRUE,glGetProgramInfoLog(program));return program;
    }
    public static void main(String[] args) {
        var errors=GLFWErrorCallback.createPrint(System.err);glfwSetErrorCallback(errors);
        glfwInitHint(GLFW_PLATFORM, GLFW_PLATFORM_X11);
        check(glfwInit(),"GLFW initialization failed");
        glfwDefaultWindowHints();glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,3);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,3);
        glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_CORE_PROFILE);
        long window=glfwCreateWindow(32,32,"Uniform checks",0,0);
        check(window!=0,"OpenGL context creation failed");
        try {
            glfwMakeContextCurrent(window);GL.createCapabilities();
            int a=program(),b=program(),c=program();
            try {
                int location=glGetUniformLocation(a,"TestValue");check(location>=0,"Uniform must be active");
                glUseProgram(b);
                UniformProgramScope.upload(a,()->glUniform1f(location,7.5f));
                check(glGetInteger(GL_CURRENT_PROGRAM)==b,"Upload must restore the original program");
                check(glGetUniformf(a,location)==7.5f,"Upload must reach the requested shader program");
                glUseProgram(a);
                UniformProgramScope.upload(a,()->glUniform1f(location,2.5f));
                check(glGetInteger(GL_CURRENT_PROGRAM)==a && glGetUniformf(a,location)==2.5f,"Already-bound programs must remain bound");
                glUseProgram(b);
                try {UniformProgramScope.upload(a,()->{throw new IllegalStateException("test failure");});throw new AssertionError("Expected upload failure");}
                catch(IllegalStateException expected) { }
                check(glGetInteger(GL_CURRENT_PROGRAM)==b,"Upload failure must restore the original program");
                UniformProgramScope.upload(a,()->{
                    UniformProgramScope.upload(c,()->check(glGetInteger(GL_CURRENT_PROGRAM)==c,"Nested upload must bind its own program"));
                    check(glGetInteger(GL_CURRENT_PROGRAM)==a,"Nested upload must restore the outer program");
                });
                check(glGetInteger(GL_CURRENT_PROGRAM)==b,"Outer upload must restore the original program after nesting");
                check(glGetError()==GL_NO_ERROR,"Uniform checks must not leave OpenGL errors");
            } finally {glUseProgram(0);glDeleteProgram(a);glDeleteProgram(b);glDeleteProgram(c);}
            System.out.println(ScalarUniformViewChecks.run()+" actual scalar uniform view checks passed");
            int blendChecks=BlendStateChecks.run();
            System.out.println(ProgramBlendStateChecks.run()+" nested program blend-ownership checks passed");
            System.out.println(TextureHandleChecks.run()+" actual GL texture ownership checks passed");
            System.out.println(blendChecks+" native OpenGL blend-state checks passed");
            int pixelChecks=PixelUploadChecks.run();
            System.out.println(pixelChecks+" actual OpenGL pixel upload checks passed");
            System.out.println(checks+" actual OpenGL uniform upload checks passed");
        } finally {GL.setCapabilities(null);glfwDestroyWindow(window);glfwTerminate();glfwSetErrorCallback(null);errors.free();}
    }
}
