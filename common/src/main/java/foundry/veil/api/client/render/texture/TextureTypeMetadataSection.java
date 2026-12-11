package foundry.veil.api.client.render.texture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public record TextureTypeMetadataSection(TextureType type) {
    private static final Codec<TextureType> TEXTURE_TYPE_CODEC = Codec.STRING.comapFlatMap(name -> {
        for (TextureType type : TextureType.values()) {
            if (type.serializedName().equalsIgnoreCase(name)) return DataResult.success(type);
        }
        return DataResult.error(() -> "Unknown texture type: " + name + ". Expected one of "
                + Arrays.stream(TextureType.values()).map(TextureType::serializedName).collect(Collectors.joining(", ")));
    }, TextureType::serializedName);

    public static final Codec<TextureTypeMetadataSection> CODEC = TEXTURE_TYPE_CODEC
            .optionalFieldOf("type", TextureType.TEXTURE_2D).xmap(TextureTypeMetadataSection::new, TextureTypeMetadataSection::type).codec();
    public static final MetadataSectionType<TextureTypeMetadataSection> TYPE = new MetadataSectionType<>("veil:texture_type", CODEC);

    public enum TextureType {
        TEXTURE_2D,
        TEXTURE_2D_ARRAY,
        TEXTURE_CUBE_MAP;

        private String serializedName() { return name().substring(8).toLowerCase(Locale.ROOT); }
    }
}
