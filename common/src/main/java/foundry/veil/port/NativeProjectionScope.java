package foundry.veil.port;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Owns a native projection UBO while preserving the caller's exact buffer slice and type. */
public final class NativeProjectionScope implements AutoCloseable {
    private final GpuBufferSlice previous=RenderSystem.getProjectionMatrixBuffer();
    private final ProjectionType previousType=RenderSystem.getProjectionType();
    private final ProjectionMatrixBuffer buffer=new ProjectionMatrixBuffer("Veil scoped projection");
    private boolean closed;
    private NativeProjectionScope(Matrix4fc matrix,ProjectionType type){
        try{RenderSystem.setProjectionMatrix(buffer.getBuffer(new Matrix4f(matrix)),type);}
        catch(Throwable failure){buffer.close();throw failure;}
    }
    public static NativeProjectionScope open(Matrix4fc matrix,ProjectionType type){RenderSystem.assertOnRenderThread();return new NativeProjectionScope(matrix,type);}
    @Override public void close(){if(closed)return;closed=true;try{RenderSystem.setProjectionMatrix(previous,previousType);}finally{buffer.close();}}
}
