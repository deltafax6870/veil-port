package foundry.veil.api.client.render.vertex;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import java.util.Objects;

import static com.mojang.blaze3d.vertex.VertexFormatElement.*;

public class VeilVertexFormat {

    public static final VertexFormatElement BONE_INDEX = register(0, VertexFormatElement.Type.USHORT, false, 1);

    public static final VertexFormat SKINNED_MESH = VertexFormat.builder()
            .add("Position", POSITION)
            .add("Color", COLOR)
            .add("UV0", UV0) // texture coordinates
            .add("UV1", UV1) // lightmap coordinates
            .add("UV2", UV2) // overlay coordinates
            .add("Normal", NORMAL)
            .padding(1)
            .add("BoneIndex", BONE_INDEX)
            .padding(2)
            .build();
    public static final VertexFormat QUASAR_PARTICLE = VertexFormat.builder()
            .add("Position", POSITION)
            .add("Normal", NORMAL)
            .padding(1)
            .build();

    /** Registers a native element without exceeding the renderer's 32-bit element mask. */
    public static synchronized VertexFormatElement register(int index, VertexFormatElement.Type type,
                                                            boolean normalized, int count) {
        Objects.requireNonNull(type, "type");
        if (index < 0 || count < 1 || count > 4) {
            throw new IllegalArgumentException("Vertex elements require a nonnegative index and one to four components");
        }
        for (int id = 0; id < VertexFormatElement.MAX_COUNT; id++) {
            if (VertexFormatElement.byId(id) == null) {
                return VertexFormatElement.register(id, index, type, normalized, count);
            }
        }
        throw new IllegalStateException("All native vertex element IDs are occupied");
    }
}
