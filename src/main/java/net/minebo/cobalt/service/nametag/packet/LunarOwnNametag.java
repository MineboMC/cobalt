package net.minebo.cobalt.service.nametag.packet;

import com.lunarclient.apollo.Apollo;
import com.lunarclient.apollo.module.nametag.NametagModule;
import net.kyori.adventure.text.Component;
import net.minebo.cobalt.service.nametag.Nametag;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lunar can show your own nametag, but a team can only color your own name with the 16 colors. Apollo hands Lunar
 * the whole line instead, hex and gradients included. Every Apollo reference lives in {@link ApolloNametags}, which
 * the JVM only loads once Apollo is known to be installed.
 */
public final class LunarOwnNametag {

    /** The line each player's Lunar client was last given, so it's only sent again when it changes. */
    private static final Map<UUID, Component> SENT = new ConcurrentHashMap<>();

    private LunarOwnNametag() {}

    /** Called on every refresh: Apollo only knows a Lunar player a few seconds after they join. */
    public static void update(Player player, Nametag nametag) {
        if (Bukkit.getPluginManager().getPlugin("Apollo-Bukkit") == null) return;

        Component line = nametag.visible() ? line(player, nametag) : null;
        try {
            if (!ApolloNametags.isLunar(player)) {
                SENT.remove(player.getUniqueId());
                return;
            }
            if (line == null) {
                if (SENT.remove(player.getUniqueId()) != null) ApolloNametags.reset(player);
                return;
            }
            if (line.equals(SENT.get(player.getUniqueId()))) return;
            ApolloNametags.show(player, line);
            SENT.put(player.getUniqueId(), line);
        } catch (LinkageError ignored) {
            // an Apollo version without these classes
        }
    }

    public static void forget(Player player) {
        SENT.remove(player.getUniqueId());
    }

    private static Component line(Player player, Nametag nametag) {
        return Component.empty()
                .append(Coloring.toComponent(nametag.prefix()))
                .append(nametag.name() != null ? nametag.name() : Component.text(player.getName(), nametag.color()))
                .append(Coloring.toComponent(nametag.suffix()));
    }

    private static final class ApolloNametags {

        static boolean isLunar(Player player) {
            return Apollo.getPlayerManager().getPlayer(player.getUniqueId()).isPresent();
        }

        static void show(Player player, Component line) {
            Apollo.getPlayerManager().getPlayer(player.getUniqueId()).ifPresent(apolloPlayer ->
                    Apollo.getModuleManager().getModule(NametagModule.class).overrideNametag(apolloPlayer, player.getUniqueId(),
                            com.lunarclient.apollo.module.nametag.Nametag.builder().lines(List.of(line)).build()));
        }

        static void reset(Player player) {
            Apollo.getPlayerManager().getPlayer(player.getUniqueId()).ifPresent(apolloPlayer ->
                    Apollo.getModuleManager().getModule(NametagModule.class).resetNametag(apolloPlayer, player.getUniqueId()));
        }
    }
}
