package foundry.veil.port;

import com.mojang.blaze3d.vertex.*;
import foundry.veil.api.client.render.vertex.VertexArray;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.chunk.*;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;
import java.util.*;

/** Custom native model quads retain their actual light, tint, UV and material data. */
public final class CustomChunkLayers {
    private CustomChunkLayers(){}
    private static volatile Set<RenderType> registered=Set.of();
    public static void register(Collection<RenderType> types){
        for(var type:types)if(type.mode()!=VertexFormat.Mode.QUADS)throw new IllegalArgumentException("Chunk geometry requires quad primitives: "+type);
        registered=Set.copyOf(types);
    }
    public interface Results {Map<RenderType,Mesh> veil$takeCustomMeshes();void veil$customMeshes(Map<RenderType,Mesh> meshes);}
    public interface Section {Map<RenderType,Mesh> veil$customMeshes();}
    public static final class Build implements AutoCloseable {
        private final Map<RenderType,ByteBufferBuilder> memory=new IdentityHashMap<>();
        private final Map<RenderType,BufferBuilder> builders=new IdentityHashMap<>();
        private boolean transferred;
        public boolean capture(float x,float y,float z,net.minecraft.client.resources.model.geometry.BakedQuad quad,QuadInstance instance){
            var type=quad.materialInfo().itemRenderType();if(!registered.contains(type))return false;
            var builder=builders.computeIfAbsent(type,key->{var buffer=new ByteBufferBuilder(key.bufferSize());memory.put(key,buffer);return new BufferBuilder(buffer,key.mode(),key.format());});
            builder.putBlockBakedQuad(x,y,z,quad,instance);return true;
        }
        public void finish(SectionCompiler.Results results){
            var meshes=new IdentityHashMap<RenderType,Mesh>();
            try{
                for(var entry:builders.entrySet()){
                    var data=entry.getValue().build();var allocator=memory.remove(entry.getKey());
                    if(data==null)allocator.close();else meshes.put(entry.getKey(),new Mesh(data,allocator));
                }
                ((Results)(Object)results).veil$customMeshes(meshes);transferred=true;
            }catch(Throwable failure){meshes.values().forEach(Mesh::close);throw failure;}
        }
        @Override public void close(){if(!transferred)memory.values().forEach(ByteBufferBuilder::close);memory.clear();builders.clear();}
    }
    public static final class Mesh implements AutoCloseable {
        private MeshData pending;private ByteBufferBuilder memory;private VertexArray uploaded;private boolean closed;
        private Mesh(MeshData pending,ByteBufferBuilder memory){this.pending=pending;this.memory=memory;}
        public synchronized void draw(RenderType type){
            if(closed)return;
            if(uploaded==null){
                var candidate=VertexArray.create();try{candidate.upload(pending,VertexArray.DrawUsage.STATIC);uploaded=candidate;}
                catch(Throwable failure){candidate.free();throw failure;}finally{pending=null;memory.close();memory=null;}
            }
            uploaded.bind();uploaded.drawWithRenderType(type);
        }
        @Override public synchronized void close(){
            if(closed)return;closed=true;
            if(pending!=null){pending.close();pending=null;}if(memory!=null){memory.close();memory=null;}
            if(uploaded!=null){var release=uploaded;uploaded=null;Minecraft.getInstance().execute(release::free);}
        }
    }
    public static void draw(RenderType type,List<SectionRenderDispatcher.RenderSection> visible,double x,double y,double z,Matrix4fc view,Matrix4fc projection){
        var selected=type.sortOnUpload()?visible.reversed():visible;
        try(var projected=NativeProjectionScope.open(projection,com.mojang.blaze3d.ProjectionType.PERSPECTIVE)){
            var matrices=com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();matrices.pushMatrix();
            try{
                for(var section:selected){
                    if(!(section.getSectionMesh() instanceof Section extension))continue;
                    var mesh=extension.veil$customMeshes().get(type);if(mesh==null)continue;
                    var origin=section.getRenderOrigin();matrices.set(view).translate((float)(origin.getX()-x),(float)(origin.getY()-y),(float)(origin.getZ()-z));mesh.draw(type);
                }
            }finally{matrices.popMatrix();VertexArray.unbind();}
        }
    }
}
