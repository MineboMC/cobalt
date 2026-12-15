package net.minebo.cobalt.service.tablist;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Comparator;

public interface TabListProvider {

    TabLayout provide(Player player);

    default TabListMode getMode() {
        return TabListMode.LEGACY;
    }

    /**
     * In MODERN mode, the order real players are listed in, first to last. The same for every viewer.
     * Null leaves it to the client, which sorts by name.
     */
    default Comparator<Player> getOrder() {
        return null;
    }

    default Component getHeader(Player player) {
        return Component.empty();
    }

    default Component getFooter(Player player) {
        return Component.empty();
    }
}
