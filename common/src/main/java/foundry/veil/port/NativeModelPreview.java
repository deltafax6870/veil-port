package foundry.veil.port;

import net.minecraft.client.resources.model.*;
import net.minecraft.client.resources.model.geometry.*;
import net.minecraft.client.resources.model.sprite.*;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.*;
import net.minecraft.server.packs.resources.ResourceProvider;
import java.io.*;
import java.util.*;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Bakes edited model JSON through native parent resolution, materials and geometry loaders. */
public final class NativeModelPreview {
    private NativeModelPreview(){}
    public static List<BakedQuad> bake(Identifier file,Reader root,ResourceProvider resources,SpriteGetter sprites){
        var files=new FileToIdConverter("models",".json");var id=files.fileToId(file);
        var top=net.neoforged.neoforge.client.model.UnbakedModelParser.parse(root);
        Map<Identifier,UnbakedModel> unbaked=new HashMap<>(){
            @Override public UnbakedModel get(Object key){
                var loaded=super.get(key);if(loaded!=null || !(key instanceof Identifier requested))return loaded;
                try(var reader=resources.openAsReader(files.idToFile(requested))){loaded=net.neoforged.neoforge.client.model.UnbakedModelParser.parse(reader);}
                catch(IOException failure){throw new IllegalStateException("Cannot resolve preview model dependency: "+requested,failure);}
                put(requested,loaded);return loaded;
            }
        };
        unbaked.put(id,top);
        var discovery=new ModelDiscovery(unbaked,MissingCuboidModel.missingModel());
        discovery.addRoot(resolver->resolver.markDependency(id));
        var resolved=discovery.resolve();var model=resolved.get(id);
        if(model==null)throw new IllegalArgumentException("Model contains a cyclic dependency: "+id);
        MaterialBaker materials=new MaterialBaker(){
            public Material.Baked get(Material material,ModelDebugName name){return new Material.Baked(sprites.get(new SpriteId(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS,material.sprite())),material.forceTranslucent());}
            public Material.Baked reportMissingReference(String reference,ModelDebugName name){return get(new Material(MissingTextureAtlasSprite.getLocation()),name);}
        };
        var interner=new Interner();var missing=ModelBakery.MissingModels.bake(discovery.missingModel(),materials,interner);
        ModelBaker baker=new ModelBaker(){
            private final Map<SharedOperationKey<?>,Object> operations=new HashMap<>();
            public ResolvedModel getModel(Identifier requested){return resolved.getOrDefault(requested,discovery.missingModel());}
            public BlockStateModelPart missingBlockModelPart(){return missing.blockPart();}
            public MaterialBaker materials(){return materials;}
            public ModelBaker.Interner interner(){return interner;}
            @SuppressWarnings("unchecked") public <T>T compute(SharedOperationKey<T> key){return (T)operations.computeIfAbsent(key,ignored->key.compute(this));}
        };
        return List.copyOf(model.bakeTopGeometry(model.getTopTextureSlots(),baker,BlockModelRotation.IDENTITY).getAll());
    }
    private static final class Interner implements ModelBaker.Interner {
        private final Map<Object,Object> values=new HashMap<>();
        @SuppressWarnings("unchecked") private <T>T intern(T value){return (T)values.computeIfAbsent(value,key->key);}
        public Vector3fc vector(Vector3fc value){return intern(new Vector3f(value));}
        public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo value){return intern(value);}
        public net.neoforged.neoforge.client.model.quad.BakedNormals normals(net.neoforged.neoforge.client.model.quad.BakedNormals value){return intern(value);}
        public net.neoforged.neoforge.client.model.quad.BakedColors colors(net.neoforged.neoforge.client.model.quad.BakedColors value){return intern(value);}
    }
}
