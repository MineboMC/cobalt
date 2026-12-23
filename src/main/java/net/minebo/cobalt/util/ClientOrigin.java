package net.minebo.cobalt.util;

import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

/**
 * Raid's server moves a staff member's client origin while they're in staff mode, but only for packets
 * the server encodes itself. Packet entities sent through PacketEvents skip that, so they're shifted here.
 */
public final class ClientOrigin {

    // written by the server's StaffCoordinates
    private static final NamespacedKey KEY = new NamespacedKey("raid", "staff_origin");

    private ClientOrigin() {}

    /** Shifts the packet in place for this viewer. Only use it on a packet sent to one viewer. */
    public static <T extends PacketWrapper<?>> T shift(Player viewer, T packet) {
        int[] origin = viewer.getPersistentDataContainer().get(KEY, PersistentDataType.INTEGER_ARRAY);
        if (origin == null || origin.length != 2) return packet;

        if (packet instanceof WrapperPlayServerSpawnEntity spawn) {
            spawn.setPosition(spawn.getPosition().add(origin[0], 0, origin[1]));
        } else if (packet instanceof WrapperPlayServerEntityTeleport teleport) {
            teleport.setPosition(teleport.getPosition().add(origin[0], 0, origin[1]));
        }
        return packet;
    }
}
