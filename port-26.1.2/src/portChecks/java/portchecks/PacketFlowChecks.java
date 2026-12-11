package portchecks;

import foundry.veil.port.ClientboundPackets;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import java.util.List;

public final class PacketFlowChecks {
    public static void main(String[] args) {
        var clientbound = new ClientboundKeepAlivePacket(42);
        if (ClientboundPackets.require(clientbound) != clientbound) throw new AssertionError("Tracking must preserve common clientbound packet identity");
        var bundle = new ClientboundBundlePacket(List.of(clientbound));
        if (ClientboundPackets.require(bundle) != bundle) throw new AssertionError("Tracking must preserve game packet bundles");
        try {
            ClientboundPackets.require(new ServerboundKeepAlivePacket(42));
            throw new AssertionError("Serverbound packets must be rejected by tracking sinks");
        } catch (IllegalArgumentException expected) { }
        System.out.println("3 native packet-direction checks passed");
    }
}
