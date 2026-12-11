package foundry.veil.port;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import java.util.Objects;

/** Validates the packet direction before using the native typed tracking broadcaster. */
public final class ClientboundPackets {
    private ClientboundPackets() {}

    @SuppressWarnings("unchecked")
    public static Packet<? super ClientGamePacketListener> require(Packet<?> packet) {
        Objects.requireNonNull(packet, "packet");
        if (packet.type().flow() != PacketFlow.CLIENTBOUND) {
            throw new IllegalArgumentException("Tracking sinks require a clientbound packet: " + packet.type());
        }
        return (Packet<? super ClientGamePacketListener>) packet;
    }
}
