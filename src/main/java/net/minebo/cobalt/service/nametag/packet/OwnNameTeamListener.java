package net.minebo.cobalt.service.nametag.packet;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.TeamMode;

import java.util.List;

/**
 * A client can only have a name on one team, so any other team that lists you (Paper's collideRule team when player
 * collisions are off, for one) pulls you off your nametag's and turns your own name white. Everyone else knows you by
 * your hidden name, which those teams never have, so only your own name needs taking out. The nametag's own packets
 * are sent silently and never come through here.
 */
public final class OwnNameTeamListener extends PacketListenerAbstract {

    public OwnNameTeamListener() {
        super(PacketListenerPriority.NORMAL);
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.TEAMS) return;

        WrapperPlayServerTeams packet = new WrapperPlayServerTeams(event);
        TeamMode mode = packet.getTeamMode();
        if (mode != TeamMode.CREATE && mode != TeamMode.ADD_ENTITIES && mode != TeamMode.REMOVE_ENTITIES) return;

        String ownName = event.getUser().getName();
        if (!packet.getPlayers().contains(ownName)) return;

        List<String> others = packet.getPlayers().stream().filter(name -> !name.equals(ownName)).toList();
        if (others.isEmpty() && mode != TeamMode.CREATE) {
            event.setCancelled(true);
            return;
        }
        packet.setPlayers(others);
        event.markForReEncode(true);
    }
}
