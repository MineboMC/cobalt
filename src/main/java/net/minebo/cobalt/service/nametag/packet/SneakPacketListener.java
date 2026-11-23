package net.minebo.cobalt.service.nametag.packet;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import net.minebo.cobalt.service.nametag.Nametag;
import net.minebo.cobalt.service.nametag.state.NametagTracker;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * The client dims a name and stops it showing through walls when its player's sneaking flag is set. Their crouch
 * comes from their pose instead, so for a nametag that's shown while sneaking the flag's taken out and the pose left.
 */
public final class SneakPacketListener extends PacketListenerAbstract {

    private static final int FLAGS_INDEX = 0;
    private static final byte SNEAKING = 0x02;

    private final NametagTracker tracker;

    public SneakPacketListener(NametagTracker tracker) {
        super(PacketListenerPriority.NORMAL);
        this.tracker = tracker;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.ENTITY_METADATA) return;
        if (!(event.getPlayer() instanceof Player viewer)) return;

        WrapperPlayServerEntityMetadata packet = new WrapperPlayServerEntityMetadata(event);
        if (packet.getEntityId() == viewer.getEntityId()) return; // your own client knows you're sneaking
        Player target = playerWithId(packet.getEntityId());
        if (target == null) return;

        Nametag nametag = tracker.get(viewer).map(state -> state.get(target.getUniqueId())).orElse(null);
        if (nametag == null || !nametag.shownWhileSneaking()) return;

        for (EntityData<?> data : packet.getEntityMetadata()) {
            if (data.getIndex() == FLAGS_INDEX && data.getValue() instanceof Byte flags && (flags & SNEAKING) != 0) {
                ((EntityData<Byte>) data).setValue((byte) (flags & ~SNEAKING));
                event.markForReEncode(true);
            }
        }
    }

    private static Player playerWithId(int entityId) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getEntityId() == entityId) return player;
        }
        return null;
    }
}
