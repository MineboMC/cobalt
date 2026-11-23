package net.minebo.cobalt.service.nametag.packet;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate.Action;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate.PlayerInfo;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.EnumSet;
import java.util.UUID;

/** Swaps other players' names for their {@link HiddenNames} as the viewer's client first learns about them. */
public final class HiddenNameListener extends PacketListenerAbstract {

    public HiddenNameListener() {
        super(PacketListenerPriority.NORMAL);
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.PLAYER_INFO_UPDATE) return;
        if (!(event.getPlayer() instanceof Player viewer)) return;

        WrapperPlayServerPlayerInfoUpdate packet = new WrapperPlayServerPlayerInfoUpdate(event);
        if (!packet.getActions().contains(Action.ADD_PLAYER)) return;

        boolean changed = false;
        for (PlayerInfo entry : packet.getEntries()) {
            UUID id = entry.getProfileId();
            if (id.equals(viewer.getUniqueId()) || Bukkit.getPlayer(id) == null) continue; // NPCs keep theirs

            String realName = entry.getGameProfile().getName();
            entry.getGameProfile().setName(HiddenNames.of(id));
            // the tab list falls back to the profile name, so it gets the real one
            if (entry.getDisplayName() == null) entry.setDisplayName(Component.text(realName));
            changed = true;
        }
        if (!changed) return;

        EnumSet<Action> actions = EnumSet.copyOf(packet.getActions());
        actions.add(Action.UPDATE_DISPLAY_NAME);
        packet.setActions(actions);
        event.markForReEncode(true);
    }
}
