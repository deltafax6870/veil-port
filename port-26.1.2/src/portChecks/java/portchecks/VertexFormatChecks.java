package portchecks;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import foundry.veil.api.client.util.VertexFormatCodec;

public final class VertexFormatChecks {
    private static int checks;
    private static void check(boolean valid,String message) {checks++;if(!valid)throw new AssertionError(message);}
    public static void main(String[] args) {
        for(var entry:VertexFormatCodec.getDefaultFormats().entrySet()) {
            var format=VertexFormatCodec.CODEC.parse(JsonOps.INSTANCE,new JsonPrimitive(entry.getKey().toLowerCase(java.util.Locale.ROOT))).getOrThrow();
            check(format.equals(entry.getValue()),"Legacy format names must remain case-insensitive");
            var encoded=VertexFormatCodec.CODEC.encodeStart(JsonOps.INSTANCE,format).getOrThrow();
            check(VertexFormatCodec.CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow().equals(format),"Named native formats must round-trip");
        }
        check(VertexFormatCodec.getDefaultFormats().get("BLIT_SCREEN")==DefaultVertexFormat.POSITION,"Legacy blit format must retain its verified position-only layout");
        check(VertexFormatCodec.getDefaultFormats().get("NEW_ENTITY")==DefaultVertexFormat.ENTITY,"Legacy entity name must map to the native entity format");
        check(DefaultVertexFormat.ENTITY.getVertexSize()==36,"Native entity stride must retain overlay, lightmap and normal storage");
        check(DefaultVertexFormat.ENTITY.getOffset(VertexFormatElement.NORMAL)==32,"Native entity normals must retain their byte offset");
        check(VertexFormatCodec.ELEMENT_CODEC.parse(JsonOps.INSTANCE,new JsonPrimitive("uv")).getOrThrow()==VertexFormatElement.UV0,"Legacy UV alias must resolve to UV0");
        check(VertexFormatCodec.ELEMENT_CODEC.parse(JsonOps.INSTANCE,new JsonPrimitive("color")).getOrThrow().normalized(),"Color elements must use native normalization");
        check(VertexFormatCodec.ELEMENT_CODEC.parse(JsonOps.INSTANCE,JsonParser.parseString("{\"type\":\"invalid\"}")).error().isPresent(),"Unsupported element objects must produce a codec error rather than dereference an unfinished codec");
        check(VertexFormatCodec.CODEC.parse(JsonOps.INSTANCE,new JsonPrimitive("unknown_format")).error().isPresent(),"Unknown format names must fail cleanly");
        check(VertexFormatCodec.BUFFER_SIZE_CODEC.parse(JsonOps.INSTANCE,new JsonPrimitive(65536)).getOrThrow()==65536,"Explicit buffer capacities must survive native format migration");
        check(VertexFormatCodec.BUFFER_SIZE_CODEC.parse(JsonOps.INSTANCE,new JsonPrimitive(-1)).error().isPresent(),"Negative buffer capacities must be rejected");
        var size=VertexFormatCodec.BUFFER_SIZE_CODEC.parse(JsonOps.INSTANCE,new JsonPrimitive("big")).getOrThrow();
        check(size>0,"Named buffer capacities must remain usable");
        check(VertexFormatCodec.BUFFER_SIZE_CODEC.parse(JsonOps.INSTANCE,VertexFormatCodec.BUFFER_SIZE_CODEC.encodeStart(JsonOps.INSTANCE,size).getOrThrow()).getOrThrow().equals(size),"Named buffer capacities must round-trip");
        var skinned = foundry.veil.api.client.render.vertex.VeilVertexFormat.SKINNED_MESH;
        var bone = foundry.veil.api.client.render.vertex.VeilVertexFormat.BONE_INDEX;
        check(skinned.getVertexSize()==40,"Skinned vertices must meet native four-byte stride alignment");
        check(skinned.getOffset(bone)==36,"Bone indices must be short-aligned after normal padding");
        check(bone.type()==VertexFormatElement.Type.USHORT && !bone.normalized() && bone.count()==1,
                "Bone indices must retain unsigned integer input semantics");
        check(skinned.getOffset(VertexFormatElement.NORMAL)==32 && skinned.getOffset(VertexFormatElement.UV2)==28,
                "Adding the bone index must preserve entity normal and lightmap offsets");
        check(foundry.veil.api.client.render.vertex.VeilVertexFormat.QUASAR_PARTICLE.getVertexSize()==16,
                "Particle position/normal vertices require trailing native alignment");
        int before = (int)VertexFormatElement.elementsFromMask(-1).count();
        try {foundry.veil.api.client.render.vertex.VeilVertexFormat.register(0,VertexFormatElement.Type.FLOAT,false,0);throw new AssertionError("Expected invalid count rejection");}
        catch(IllegalArgumentException expected){checks++;}
        check(VertexFormatElement.elementsFromMask(-1).count()==before,"Rejected registrations must leave native element IDs intact");
        var registered = new java.util.ArrayList<VertexFormatElement>();
        for(int id=0;id<VertexFormatElement.MAX_COUNT;id++) if(VertexFormatElement.byId(id)==null) {
            var element=foundry.veil.api.client.render.vertex.VeilVertexFormat.register(0,VertexFormatElement.Type.FLOAT,false,1);
            registered.add(element);
        }
        check(registered.stream().allMatch(e -> e.id()<32 && e.mask()!=0),"Every custom attribute must retain a unique valid mask bit");
        check(registered.stream().map(VertexFormatElement::id).distinct().count()==registered.size(),"Native registration must never reuse occupied IDs");
        try {foundry.veil.api.client.render.vertex.VeilVertexFormat.register(0,VertexFormatElement.Type.FLOAT,false,1);throw new AssertionError("Expected attribute exhaustion rejection");}
        catch(IllegalStateException expected){checks++;}
        System.out.println(checks+" native vertex-format codec checks passed");
    }
}
