package foundry.veil.port;

import com.mojang.blaze3d.vertex.MeshData;
import foundry.veil.mixin.gpu.accessor.RenderTypeSetupAccessor;
import net.minecraft.client.renderer.rendertype.RenderType;
import java.util.ArrayList;
import java.util.List;

/** Native multipass render type retaining one uploaded mesh across every layer. */
public class NativeLayeredRenderType extends RenderType implements RenderTypeSetupAccessor {
    private final List<RenderType> layers;
    private final RenderType first;
    private final int bufferSize;
    private final boolean sortOnUpload;
    public NativeLayeredRenderType(RenderType first,RenderType[] additional,String name,int bufferSize,boolean sortOnUpload) {
        super(name,((RenderTypeSetupAccessor)first).veil$getSetup());
        var all=new ArrayList<RenderType>(additional.length+1);all.add(first);all.addAll(List.of(additional));
        layers=List.copyOf(all);this.first=first;this.bufferSize=bufferSize;this.sortOnUpload=sortOnUpload;
        for(var layer:layers) if(!first.format().equals(layer.format()) || first.mode()!=layer.mode()) throw new IllegalArgumentException("Render layer formats and modes must match");
    }
    @Override public String veil$getName(){return name;}
    @Override public net.minecraft.client.renderer.rendertype.RenderSetup veil$getSetup() {return ((RenderTypeSetupAccessor)first).veil$getSetup();}
    @Override public com.mojang.blaze3d.vertex.VertexFormat format() {return first.format();}
    @Override public com.mojang.blaze3d.vertex.VertexFormat.Mode mode() {return first.mode();}
    @Override public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {return first.pipeline();}
    @Override public net.minecraft.client.renderer.rendertype.OutputTarget outputTarget() {return first.outputTarget();}
    @Override public java.util.Optional<RenderType> outline() {return first.outline();}
    @Override public boolean isOutline() {return first.isOutline();}
    @Override public boolean affectsCrumbling() {return first.affectsCrumbling();}
    @Override public boolean hasBlending() {return layers.stream().anyMatch(RenderType::hasBlending);}
    @Override public void draw(MeshData mesh) {NativeLayeredMesh.draw(mesh,layers);}
    @Override public int bufferSize() {return bufferSize;}
    @Override public boolean sortOnUpload() {return sortOnUpload;}
}
