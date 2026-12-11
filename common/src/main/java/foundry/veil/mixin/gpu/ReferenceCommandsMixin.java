package foundry.veil.mixin.gpu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import foundry.veil.mixin.gpu.accessor.TextureViewStorageAccessor;
import foundry.veil.port.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Mixin;

/** Native command writes are committed to the externally owned reference surface. */
@Mixin(value=CommandEncoder.class,remap=false)
public abstract class ReferenceCommandsMixin {
    private static void before(GpuTexture texture){if(texture instanceof ReferenceTexture reference)reference.beforeWrite();}
    private static void after(GpuTexture texture){if(texture instanceof ReferenceTexture reference)reference.afterWrite();}
    private static GpuTexture storage(GpuTextureView view){return view==null?null:((TextureViewStorageAccessor)view).veil$storage();}

    @WrapMethod(method="createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;")
    private RenderPass veil$output(Supplier<String> label,GpuTextureView color,OptionalInt clear,GpuTextureView depth,OptionalDouble clearDepth,Operation<RenderPass> original){
        var colorStorage=storage(color);var depthStorage=storage(depth);var writes=new ArrayList<ReferenceTexture>(2);
        if(!ReferenceRenderTarget.colorWritesOwner(color) && colorStorage instanceof ReferenceTexture reference){reference.beforeWrite();writes.add(reference);}
        if(!ReferenceRenderTarget.depthWritesOwner(color,depthStorage) && depthStorage instanceof ReferenceTexture reference){reference.beforeWrite();writes.add(reference);}
        try(var output=TextureReferenceAccess.output(colorStorage,depthStorage)){
            var pass=original.call(label,color,clear,depth,clearDepth);((ReferencePassWrites)pass).veil$referenceWrites(writes);return pass;
        }
    }
    @WrapMethod(method="clearColorTexture")
    private void veil$clearColor(GpuTexture texture,int value,Operation<Void> original){before(texture);try{original.call(texture,value);}finally{after(texture);}}
    @WrapMethod(method="clearDepthTexture")
    private void veil$clearDepth(GpuTexture texture,double value,Operation<Void> original){before(texture);try{original.call(texture,value);}finally{after(texture);}}
    @WrapMethod(method="clearStencilTexture")
    private void veil$clearStencil(GpuTexture texture,int value,Operation<Void> original){before(texture);try{original.call(texture,value);}finally{after(texture);}}
    @WrapMethod(method="clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;D)V")
    private void veil$clearBoth(GpuTexture color,int value,GpuTexture depth,double depthValue,Operation<Void> original){before(color);before(depth);try{original.call(color,value,depth,depthValue);}finally{after(color);after(depth);}}
    @WrapMethod(method="clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;DIIII)V")
    private void veil$clearRegion(GpuTexture color,int value,GpuTexture depth,double depthValue,int x,int y,int width,int height,Operation<Void> original){before(color);before(depth);try{original.call(color,value,depth,depthValue,x,y,width,height);}finally{after(color);after(depth);}}
    @WrapMethod(method="writeToTexture(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/platform/NativeImage;IIIIIIII)V")
    private void veil$image(GpuTexture texture,NativeImage image,int mip,int layer,int x,int y,int width,int height,int sourceX,int sourceY,Operation<Void> original){before(texture);try{original.call(texture,image,mip,layer,x,y,width,height,sourceX,sourceY);}finally{after(texture);}}
    @WrapMethod(method="writeToTexture(Lcom/mojang/blaze3d/textures/GpuTexture;Ljava/nio/ByteBuffer;Lcom/mojang/blaze3d/platform/NativeImage$Format;IIIIII)V")
    private void veil$bytes(GpuTexture texture,ByteBuffer bytes,NativeImage.Format format,int mip,int layer,int x,int y,int width,int height,Operation<Void> original){before(texture);try{original.call(texture,bytes,format,mip,layer,x,y,width,height);}finally{after(texture);}}
    @WrapMethod(method="copyTextureToTexture")
    private void veil$copy(GpuTexture source,GpuTexture destination,int mip,int x,int y,int sourceX,int sourceY,int width,int height,Operation<Void> original){TextureReferenceAccess.read(source);before(destination);try{original.call(source,destination,mip,x,y,sourceX,sourceY,width,height);}finally{after(destination);}}
    @WrapMethod(method="copyTextureToBuffer(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/buffers/GpuBuffer;JLjava/lang/Runnable;IIIII)V")
    private void veil$read(GpuTexture source,GpuBuffer destination,long offset,Runnable callback,int mip,int x,int y,int width,int height,Operation<Void> original){TextureReferenceAccess.read(source);original.call(source,destination,offset,callback,mip,x,y,width,height);}
}
