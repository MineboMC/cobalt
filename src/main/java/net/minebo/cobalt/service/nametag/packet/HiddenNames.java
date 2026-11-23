package net.minebo.cobalt.service.nametag.packet;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A team can only color the name itself with one of the 16 colors, hex and gradients only work in its prefix. So
 * other players' clients know each player by a stand-in name made only of color codes, which draws as nothing, and
 * the real name goes in the prefix.
 */
public final class HiddenNames {

    private static final Map<UUID, String> NAMES = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT = new AtomicInteger();

    private HiddenNames() {}

    public static String of(UUID playerId) {
        return NAMES.computeIfAbsent(playerId, id -> encode(NEXT.getAndIncrement()));
    }

    /** What the viewer's client knows the target by, your own name's never swapped. */
    public static String entry(Player viewer, UUID targetId, String realName) {
        return viewer.getUniqueId().equals(targetId) ? realName : of(targetId);
    }

    /** Eight color codes, 16 characters, the most a name can be. */
    private static String encode(int index) {
        StringBuilder name = new StringBuilder();
        for (char digit : String.format("%08x", index).toCharArray()) {
            name.append('§').append(digit);
        }
        return name.toString();
    }
}
