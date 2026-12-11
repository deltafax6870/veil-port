package foundry.veil.forge.mixin.compat.sodium;

import foundry.veil.forge.compat.sodium.VeilNormalUniform;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.DefaultShaderInterface;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import org.joml.Matrix3f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DefaultShaderInterface.class)
public class DefaultShaderInterfaceMixin {

    @Unique private static boolean veil$diagnosed;
    @Unique
    private VeilNormalUniform veil$uniformNormalMatrix;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void init(ShaderBindingContext context, ChunkShaderOptions options, CallbackInfo ci) {
        this.veil$uniformNormalMatrix = context.bindUniformOptional("VeilNormalMatrix", VeilNormalUniform::new);
    }

    @Inject(method="setupState",at=@At("TAIL"),remap=false)
    private void veil$normalMatrix(net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass pass,net.caffeinemc.mods.sodium.client.util.FogParameters fog,
        com.mojang.blaze3d.textures.GpuSampler sampler,com.mojang.blaze3d.buffers.GpuBufferSlice globals,net.caffeinemc.mods.sodium.client.gl.buffer.GlTexelBuffer times,CallbackInfo ci){
        if(veil$uniformNormalMatrix!=null){
            veil$uniformNormalMatrix.set(foundry.veil.forge.compat.sodium.SodiumUniformSnapshots.normal(globals));
            if(!veil$diagnosed && System.getProperty("veil.port.shaderDump")!=null){
                veil$diagnosed=true;int program=org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL20C.GL_CURRENT_PROGRAM);
                float[] normal=new float[9];org.lwjgl.opengl.GL20C.glGetUniformfv(program,org.lwjgl.opengl.GL20C.glGetUniformLocation(program,"VeilNormalMatrix"),normal);
                System.out.println("Sodium normal diagnostics: fragment="+org.lwjgl.opengl.GL30C.glGetFragDataLocation(program,"VeilDynamicNormal")+", draw1="+org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL20C.GL_DRAW_BUFFER1)+", framebuffer="+org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL30C.GL_DRAW_FRAMEBUFFER_BINDING)+", matrix="+java.util.Arrays.toString(normal));
            }
        }
    }
}
