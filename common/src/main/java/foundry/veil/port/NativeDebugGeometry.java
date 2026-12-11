package foundry.veil.port;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.AABB;
public final class NativeDebugGeometry {
    private NativeDebugGeometry(){}
    public static void box(PoseStack pose,VertexConsumer consumer,AABB box,float r,float g,float b,float a){
        int color=((int)(a*255)&255)<<24|((int)(r*255)&255)<<16|((int)(g*255)&255)<<8|((int)(b*255)&255);
        net.minecraft.client.renderer.ShapeRenderer.renderShape(pose,consumer,net.minecraft.world.phys.shapes.Shapes.create(box),0,0,0,color,1f);
    }
}
