package net.minebo.cobalt.service.tablist;

import com.github.retrooper.packetevents.PacketEvents;
import net.kyori.adventure.text.Component;
import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.CService;
import net.minebo.cobalt.service.tablist.listener.TabListListener;
import net.minebo.cobalt.service.tablist.packet.TabListPacketListener;
import net.minebo.cobalt.service.tablist.packet.TabListPacketSender;
import net.minebo.cobalt.service.tablist.registry.TabListProviderRegistry;
import net.minebo.cobalt.service.tablist.state.PlayerTabState;
import net.minebo.cobalt.service.tablist.state.TabListTracker;
import net.minebo.cobalt.service.tablist.task.TabListUpdateTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class TabListService extends CService {

    private TabListProviderRegistry registry;
    private TabListTracker tracker;
    private TabListPacketSender packets;
    private TabListListener bukkitListener;
    private TabListPacketListener packetListener;
    private BukkitTask task;

    @Override
    public String getName() {
        return "Tablists";
    }

    @Override
    public void onEnable() {
        registry = new TabListProviderRegistry();
        tracker = new TabListTracker();
        packets = new TabListPacketSender();
        bukkitListener = new TabListListener(Cobalt.getInstance(), this);
        packetListener = new TabListPacketListener(tracker);

        Bukkit.getPluginManager().registerEvents(bukkitListener, Cobalt.getInstance());
        PacketEvents.getAPI().getEventManager().registerListener(packetListener);
        startTask();

        for (Player player : Bukkit.getOnlinePlayers()) {
            refresh(player);
        }
    }

    @Override
    public void onDisable() {
        if (task != null) {
            task.cancel();
            task = null;
        }

        PacketEvents.getAPI().getEventManager().unregisterListener(packetListener);
        HandlerList.unregisterAll(bukkitListener);

        for (Player player : Bukkit.getOnlinePlayers()) {
            clear(player);
        }
        tracker.clear();
    }

    public void registerProvider(TabListProvider provider, int weight) {
        registry.register(provider, weight);
        refreshAll();
    }

    public void unregisterProvider(TabListProvider provider) {
        registry.unregister(provider);
        refreshAll();
    }

    public List<TabListProvider> getProviders() {
        return registry.all();
    }

    public Optional<TabListProvider> getActiveProvider() {
        return Optional.ofNullable(registry.select());
    }

    /** Sorts real players for MODERN providers that give an order. Only players whose place changed are resent. */
    public void applyOrder() {
        TabListProvider provider = registry.select();
        if (provider == null || resolveMode(provider) != TabListMode.MODERN) return;
        Comparator<Player> order = provider.getOrder();
        if (order == null) return;

        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        try {
            players.sort(order);
        } catch (Exception exception) {
            Cobalt.getInstance().getLogger().warning("[TabList] Provider " + provider.getClass().getSimpleName() + " failed to sort: " + exception.getMessage());
            return;
        }
        // the client lists higher orders first
        for (int index = 0; index < players.size(); index++) {
            int listOrder = players.size() - index;
            Player player = players.get(index);
            if (player.getPlayerListOrder() != listOrder) player.setPlayerListOrder(listOrder);
        }
    }

    public void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            refresh(player);
        }
    }

    public void refresh(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        TabListProvider provider = registry.select();
        if (provider == null) {
            clear(player);
            return;
        }

        TabLayout layout;
        TabListMode mode;
        Component header;
        Component footer;
        try {
            mode = resolveMode(provider);
            layout = mode == TabListMode.LEGACY ? provider.provide(player) : null;
            header = provider.getHeader(player);
            footer = provider.getFooter(player);
        } catch (Exception exception) {
            Cobalt.getInstance().getLogger().warning("[TabList] Provider " + provider.getClass().getSimpleName()
                    + " failed for " + player.getName() + ": " + exception.getMessage());
            exception.printStackTrace();
            clear(player);
            return;
        }

        if (mode == TabListMode.LEGACY && layout == null) {
            clear(player);
            return;
        }

        PlayerTabState state = tracker.getOrCreate(player);
        if (mode == TabListMode.MODERN) {
            removeLegacyLayout(player, state);
        } else {
            updateLegacyLayout(player, state, layout);
            hideOnlinePlayers(player);
        }

        if (state.headerFooterChanged(header, footer)) {
            packets.sendHeaderFooter(player, header, footer);
            state.setHeaderFooter(header, footer);
        }
    }

    private TabListMode resolveMode(TabListProvider provider) {
        String configured = Cobalt.getInstance().getConfig().getString("tablist.mode", "provider").trim();
        if (configured.equalsIgnoreCase("legacy")) return TabListMode.LEGACY;
        if (configured.equalsIgnoreCase("modern")) return TabListMode.MODERN;
        return provider.getMode();
    }

    private void updateLegacyLayout(Player player, PlayerTabState state, TabLayout layout) {
        int oldCount = state.slotCount();
        int slotCount = layout.slotCount();
        state.setSlotCount(slotCount);

        if (!state.isApplied() || oldCount != slotCount) {
            applyLayout(state, layout);
            packets.resize(player, state, oldCount, slotCount);
        } else {
            for (int index = 0; index < slotCount; index++) {
                TabSlot next = layout.slot(index);
                TabSlot previous = state.slot(index);
                if (!previous.sameVisuals(next)) {
                    state.setSlot(index, next);
                    packets.updateSlot(player, state, index, previous, next);
                }
            }
        }

    }

    public void clear(Player player) {
        PlayerTabState state = tracker.get(player).orElse(null);
        if (state == null) {
            return;
        }
        removeLegacyLayout(player, state);
        if (player.isOnline() && state.headerFooterChanged(Component.empty(), Component.empty())) {
            packets.sendHeaderFooter(player, Component.empty(), Component.empty());
        }
        state.setHeaderFooter(Component.empty(), Component.empty());
    }

    private void removeLegacyLayout(Player viewer, PlayerTabState state) {
        if (state.slotCount() == 0) return;
        state.setSlotCount(0);
        if (!viewer.isOnline()) return;

        packets.removeLayout(viewer, state);
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (viewer.canSee(online) && viewer.isListed(online)) {
                packets.setPlayerListed(viewer, online.getUniqueId(), true);
            }
        }
    }

    public void handleQuit(Player player) {
        tracker.remove(player);
    }

    private void applyLayout(PlayerTabState state, TabLayout layout) {
        for (int index = 0; index < layout.slotCount(); index++) {
            state.setSlot(index, layout.slot(index));
        }
    }

    private void hideOnlinePlayers(Player viewer) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            packets.hidePlayer(viewer, online.getUniqueId());
        }
    }

    private void startTask() {
        if (task != null) {
            task.cancel();
        }
        task = new TabListUpdateTask(this).runTaskTimer(
                Cobalt.getInstance(),
                TabListUpdateTask.PERIOD_TICKS,
                TabListUpdateTask.PERIOD_TICKS
        );
    }
}
