package foundry.veil.ext;

import foundry.veil.api.client.render.rendertype.VeilRenderState;
import org.jetbrains.annotations.ApiStatus;

import java.util.Collection;

@ApiStatus.Internal
public interface CompositeStateExtension {

    void veil$addShards(Collection<VeilRenderState> shards);
}
