package foundry.veil.mixin.debug.client.profiler;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import foundry.veil.api.client.render.profiler.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.*;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @WrapOperation(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
    private void veil$world(GameRenderer renderer,DeltaTracker delta,Operation<Void> original){var p=VeilRenderProfiler.get();p.push("level",RenderProfilerCounter.STANDARD_GEOMETRY);try{original.call(renderer,delta);}finally{p.pop();}}
    @WrapOperation(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V"))
    private void veil$outline(LevelRenderer renderer,Operation<Void> original){var p=VeilRenderProfiler.get();p.push("entity_outline",RenderProfilerCounter.FRAGMENT_SHADER_INVOCATIONS);try{original.call(renderer);}finally{p.pop();}}
    @WrapOperation(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/PostChain;process(Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;)V"))
    private void veil$post(PostChain chain,RenderTarget target,GraphicsResourceAllocator allocator,Operation<Void> original){var p=VeilRenderProfiler.get();p.push("post",RenderProfilerCounter.FRAGMENT_SHADER_INVOCATIONS);try{original.call(chain,target,allocator);}finally{p.pop();}}
    @WrapOperation(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"))
    private void veil$gui(GuiRenderer renderer,GpuBufferSlice fog,Operation<Void> original){var p=VeilRenderProfiler.get();p.push("hud",RenderProfilerCounter.STANDARD_GEOMETRY);try{original.call(renderer,fog);}finally{p.pop();}}
}
