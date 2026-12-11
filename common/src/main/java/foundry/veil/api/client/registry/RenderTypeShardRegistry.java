package foundry.veil.api.client.registry;

import foundry.veil.api.client.render.rendertype.VeilRenderType;
import foundry.veil.ext.CompositeStateExtension;
import foundry.veil.api.client.render.rendertype.VeilRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.ApiStatus;

import java.util.*;
import java.util.function.Predicate;

/**
 * <p>This allows custom render type shards to be registered. This allows custom code to be run for the setup and clear state of any render type.
 * {@link RenderTypeShardRegistry#addGenericShard(Predicate, VeilRenderState...)} also allows arbitrary injection into any render type created.</p>
 * <p><strong>This should be called during mod construction/init.</strong></p>
 *
 * @author Ocelot
 */
public final class RenderTypeShardRegistry {

    private static final Map<String, List<VeilRenderState>> SHARDS = new HashMap<>();
    private static final Set<GenericShard> GENERIC_SHARDS = new HashSet<>();
    private static final Set<RenderType> CREATED_RENDER_TYPES = Collections.newSetFromMap(new WeakHashMap<>());
    private RenderTypeShardRegistry() {
    }

    /**
     * Registers a render stage. The specified shards will only be added to the specific render type.
     *
     * @param renderType The render type to add the stage to
     * @param shards     The shards to add to all matching render types
     */
    public static synchronized void addShard(RenderType renderType, VeilRenderState... shards) {
        if (shards.length == 0) {
            return;
        }
        attach(renderType,Arrays.asList(shards));
    }

    /**
     * Registers a render stage. The specified shards will be added to the specified render type during construction.
     *
     * @param name   The name of the render type to add the stage to
     * @param shards The shards to add to all matching render types
     */
    public static synchronized void addShard(String name, VeilRenderState... shards) {
        if (shards.length == 0) {
            throw new IllegalArgumentException("No shards provided");
        }
        List<VeilRenderState> newShards = Arrays.asList(shards);
        SHARDS.computeIfAbsent(name, unused -> new ArrayList<>()).addAll(newShards);

        for (RenderType renderType : CREATED_RENDER_TYPES) {
            if (name.equals(VeilRenderType.getName(renderType))) {
                attach(renderType,newShards);
            }
        }
    }

    /**
     * Registers a render stage. The specified shards will be added to all render types that match the specified filter during construction.
     *
     * @param filter The filter for what render types to add the stage to
     * @param shards The shards to add to all matching render types
     */
    public static synchronized void addGenericShard(Predicate<RenderType> filter, VeilRenderState... shards) {
        if (shards.length == 0) {
            throw new IllegalArgumentException("No shards provided");
        }
        GENERIC_SHARDS.add(new GenericShard(filter, shards));

        for (RenderType renderType : CREATED_RENDER_TYPES) {
            if (filter.test(renderType)) {
                attach(renderType,Arrays.asList(shards));
            }
        }
    }

    // Implementation

    @SuppressWarnings({"UnreachableCode", "DataFlowIssue"})
    @ApiStatus.Internal
    public static void inject(RenderType renderType) {
        List<VeilRenderState> shards = SHARDS.get(VeilRenderType.getName(renderType));
        if (shards != null) {
            shards = new ArrayList<>(shards);
        }
        for (GenericShard stage : GENERIC_SHARDS) {
            if (stage.filter.test(renderType)) {
                if (shards == null) {
                    shards = new ArrayList<>(Arrays.asList(stage.shards));
                    continue;
                }

                shards.addAll(Arrays.asList(stage.shards));
            }
        }

        if (shards != null) {
            attach(renderType,shards);
        }
        CREATED_RENDER_TYPES.add(renderType);
    }

    private static final Map<RenderType,List<VeilRenderState>> ATTACHED=new WeakHashMap<>();
    private static void attach(RenderType type,Collection<VeilRenderState> extra){
        var all=ATTACHED.computeIfAbsent(type,ignored->new ArrayList<>());all.addAll(extra);
        foundry.veil.port.NativeDrawStates.register(type,context->{
            var states=List.copyOf(all);var applied=new ArrayList<VeilRenderState>();var flags=new foundry.veil.port.NativePipelineFlags();
            try{for(var state:states){state.setupRenderState();applied.add(state);}}
            catch(Throwable failure){try{unwind(applied);}catch(Throwable cleanup){failure.addSuppressed(cleanup);}finally{flags.restore();}throw failure;}
            return ()->{try{unwind(applied);}finally{flags.restore();}};
        });
    }
    private static void unwind(List<VeilRenderState> states){Throwable failure=null;for(int i=states.size()-1;i>=0;i--)try{states.get(i).clearRenderState();}catch(Throwable error){if(failure==null)failure=error;else failure.addSuppressed(error);}if(failure instanceof RuntimeException error)throw error;if(failure instanceof Error error)throw error;}

    private record GenericShard(Predicate<RenderType> filter, VeilRenderState[] shards) {
    }
}
