package foundry.veil.impl.client.necromancer.render;

import com.mojang.blaze3d.vertex.*;
import foundry.veil.api.client.necromancer.Skeleton;
import foundry.veil.api.client.necromancer.render.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.*;
import java.util.*;

/** Extracted animation and ordinary geometry, with no retained entity references. */
public final class RecordedNecromancerFrame implements NecromancerRenderer {
    private final List<Draw> draws=new ArrayList<>();
    private final Map<RenderType,Vertices> geometry=new LinkedHashMap<>();
    private final Matrix4f transform=new Matrix4f();
    private int overlayU,overlayV,lightU,lightV,color;
    public RecordedNecromancerFrame(){reset();}
    @Override public void setUv1(int u,int v){overlayU=u;overlayV=v;}
    @Override public void setUv2(int u,int v){lightU=u;lightV=v;}
    @Override public void setColor(float r,float g,float b,float a){setColor(((int)(a*255)&255)<<24|((int)(r*255)&255)<<16|((int)(g*255)&255)<<8|((int)(b*255)&255));}
    @Override public void setColor(int color){this.color=color;}
    @Override public void setTransform(Matrix4fc transform){this.transform.set(transform);}
    @Override public void reset(){overlayU=0;overlayV=10;lightU=15;lightV=15;color=-1;transform.identity();}
    @Override public VertexConsumer getBuffer(RenderType type){return geometry.computeIfAbsent(type,ignored->new Vertices());}
    @Override public void draw(RenderType type,Skeleton skeleton,Skin skin,float partial){
        draws.add(new Draw(type,skin.snapshotPose(skeleton,partial),skin,new Matrix4f(transform),overlayU,overlayV,lightU,lightV,color));
    }
    public void submit(PoseStack pose,SubmitNodeCollector collector){
        for(var draw:draws)collector.submitCustomGeometry(pose,draw.type,(root,unused)->{
            var renderer=NecromancerRenderDispatcher.getRenderer();renderer.reset();
            try{
                renderer.setTransform(new Matrix4f(root.pose()).mul(draw.transform));renderer.setColor(draw.color);
                renderer.setUv1(draw.overlayU,draw.overlayV);renderer.setUv2(draw.lightU,draw.lightV);renderer.draw(draw.type,draw.skeleton,draw.skin,0);
            }finally{renderer.reset();}
        });
        geometry.forEach((type,vertices)->{
            var snapshot=vertices.data.stream().map(Vertex::copy).toList();
            collector.submitCustomGeometry(pose,type,(root,consumer)->{
                for(var vertex:snapshot)consumer.addVertex(root,vertex.x,vertex.y,vertex.z).setColor(vertex.color).setUv(vertex.u,vertex.v)
                    .setUv1(vertex.overlayU,vertex.overlayV).setUv2(vertex.lightU,vertex.lightV).setNormal(root,vertex.nx,vertex.ny,vertex.nz).setLineWidth(vertex.width);
            });
        });
    }
    private record Draw(RenderType type,Skeleton skeleton,Skin skin,Matrix4f transform,int overlayU,int overlayV,int lightU,int lightV,int color){}
    private static final class Vertex {
        float x,y,z,u,v,nx,ny=1,nz,width=1;int color=-1,overlayU,overlayV,lightU,lightV;
        Vertex copy(){var value=new Vertex();value.x=x;value.y=y;value.z=z;value.u=u;value.v=v;value.nx=nx;value.ny=ny;value.nz=nz;value.width=width;value.color=color;value.overlayU=overlayU;value.overlayV=overlayV;value.lightU=lightU;value.lightV=lightV;return value;}
    }
    private static final class Vertices implements VertexConsumer {
        final List<Vertex> data=new ArrayList<>();Vertex current;
        private Vertex current(){return Objects.requireNonNull(current,"Vertex attributes require a position");}
        @Override public VertexConsumer addVertex(float x,float y,float z){current=new Vertex();current.x=x;current.y=y;current.z=z;data.add(current);return this;}
        @Override public VertexConsumer setColor(int r,int g,int b,int a){return setColor((a&255)<<24|(r&255)<<16|(g&255)<<8|b&255);}
        @Override public VertexConsumer setColor(int color){current().color=color;return this;}
        @Override public VertexConsumer setUv(float u,float v){current().u=u;current().v=v;return this;}
        @Override public VertexConsumer setUv1(int u,int v){current().overlayU=u;current().overlayV=v;return this;}
        @Override public VertexConsumer setUv2(int u,int v){current().lightU=u;current().lightV=v;return this;}
        @Override public VertexConsumer setNormal(float x,float y,float z){current().nx=x;current().ny=y;current().nz=z;return this;}
        @Override public VertexConsumer setLineWidth(float width){current().width=width;return this;}
    }
}
