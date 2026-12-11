package foundry.veil.impl.client.render.shader.block;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.port.NativeBufferHandles;
import static org.lwjgl.opengl.GL30C.glBindBufferRange;

/** A non-owning native buffer range, allocated through Veil's ordinary named-block registry. */
public final class NativeShaderBlock extends ShaderBlockImpl<GpuBufferSlice> {
    public NativeShaderBlock(){super(BufferBinding.UNIFORM);}
    @Override public void bind(int index){
        var slice=java.util.Objects.requireNonNull(value,"No native uniform range supplied");
        glBindBufferRange(binding.getGlType(),index,NativeBufferHandles.id(slice.buffer()),slice.offset(),slice.length());
    }
    @Override public void unbind(int index){org.lwjgl.opengl.GL30C.glBindBufferBase(binding.getGlType(),index,0);}
    /** The native buffer remains owned by the command encoder's caller. */
    @Override public void free(){VeilRenderSystem.unbind(this);value=null;}
}
