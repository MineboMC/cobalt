package net.minebo.cobalt.service.nametag;

import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.CService;
import net.minebo.cobalt.service.nametag.listener.NametagListener;
import net.minebo.cobalt.service.nametag.packet.HiddenNameListener;
import net.minebo.cobalt.service.nametag.packet.LunarOwnNametag;
import net.minebo.cobalt.service.nametag.packet.NametagPacketSender;
import net.minebo.cobalt.service.nametag.packet.OwnNameTeamListener;
import net.minebo.cobalt.service.nametag.packet.SneakPacketListener;
import com.github.retrooper.packetevents.PacketEvents;
import net.minebo.cobalt.service.nametag.registry.NametagProviderRegistry;
import net.minebo.cobalt.service.nametag.state.NametagTracker;
import net.minebo.cobalt.service.nametag.state.ViewerNametagState;
import net.minebo.cobalt.service.nametag.task.NametagUpdateTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class NametagService extends CService {

    private NametagProviderRegistry registry;
    private NametagTracker tracker;
    private NametagPacketSender packets;
    private NametagListener bukkitListener;
    private SneakPacketListener sneakListener;
    private HiddenNameListener hiddenNameListener;
    private OwnNameTeamListener ownNameTeamListener;
    private BukkitTask task;

    @Override
    public String getName() {
        return "Nametags";
    }

    @Override
    public void onEnable() {
        registry = new NametagProviderRegistry();
        tracker = new NametagTracker();
        packets = new NametagPacketSender();
        bukkitListener = new NametagListener(this);

        sneakListener = new SneakPacketListener(tracker);
        hiddenNameListener = new HiddenNameListener();
        ownNameTeamListener = new OwnNameTeamListener();

        Bukkit.getPluginManager().registerEvents(bukkitListener, Cobalt.getInstance());
        PacketEvents.getAPI().getEventManager().registerListener(sneakListener);
        PacketEvents.getAPI().getEventManager().registerListener(hiddenNameListener);
        PacketEvents.getAPI().getEventManager().registerListener(ownNameTeamListener);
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
        HandlerList.unregisterAll(bukkitListener);
        PacketEvents.getAPI().getEventManager().unregisterListener(sneakListener);
        PacketEvents.getAPI().getEventManager().unregisterListener(hiddenNameListener);
        PacketEvents.getAPI().getEventManager().unregisterListener(ownNameTeamListener);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            clear(viewer);
        }
        tracker.clear();
    }

    public void registerProvider(NametagProvider provider, int weight) {
        registry.register(provider, weight);
        refreshAll();
    }

    public void unregisterProvider(NametagProvider provider) {
        registry.unregister(provider);
        refreshAll();
    }

    public List<NametagProvider> getProviders() {
        return registry.all();
    }

    public Optional<NametagProvider> getActiveProvider() {
        return Optional.ofNullable(registry.select());
    }

    public void refreshAll() {
        // every pair of players is checked, so take the player list once instead of once per viewer
        List<Player> online = List.copyOf(Bukkit.getOnlinePlayers());
        NametagProvider provider = registry.select();
        for (Player viewer : online) {
            refreshViewer(viewer, online, provider);
        }
    }

    public void refresh(Player viewer) {
        if (viewer == null || !viewer.isOnline()) {
            return;
        }
        refreshViewer(viewer, List.copyOf(Bukkit.getOnlinePlayers()), registry.select());
    }

    /** Everyone in online is online right now, so the per-pair online checks are skipped. */
    private void refreshViewer(Player viewer, List<Player> online, NametagProvider provider) {
        ViewerNametagState state = tracker.getOrCreate(viewer);
        boolean belowName = false;
        for (Player target : online) {
            belowName |= !update(viewer, target, provider, state).belowName().isEmpty();
        }
        // anyone left over has logged off and is cleaned up by handleQuit, still counted until then like before
        if (!belowName) belowName = state.all().values().stream().anyMatch(nametag -> !nametag.belowName().isEmpty());
        packets.showBelowName(viewer, belowName);
    }

    public void refreshTarget(Player target) {
        if (target == null || !target.isOnline()) {
            return;
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            refresh(viewer, target);
        }
    }

    /** Resends target's team as is, so a change to whether they can be pushed reaches every client. */
    public void refreshCollision(Player target) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Nametag current = tracker.getOrCreate(viewer).get(target.getUniqueId());
            if (current != null) packets.update(viewer, target, current, current);
        }
    }

    public void refresh(Player viewer, Player target) {
        if (viewer == null || target == null || !viewer.isOnline() || !target.isOnline()) {
            return;
        }
        update(viewer, target, registry.select(), tracker.getOrCreate(viewer));
    }

    /** Works out target's nametag for viewer and sends it if it changed. Returns what the viewer now has. */
    private Nametag update(Player viewer, Player target, NametagProvider provider, ViewerNametagState state) {
        Nametag next = null;
        if (provider != null) {
            try {
                next = provider.provide(viewer, target);
            } catch (Exception exception) {
                Cobalt.getInstance().getLogger().warning("[Nametag] Provider " + provider.getClass().getSimpleName()
                        + " failed for " + viewer.getName() + " -> " + target.getName() + ": " + exception.getMessage());
                exception.printStackTrace();
            }
        }
        // the client only has a stand-in name for them, their real one is drawn by the team
        if (next == null) next = Nametag.of("", "");

        if (viewer == target) LunarOwnNametag.update(viewer, next);

        Nametag previous = state.get(target.getUniqueId());
        if (!next.belowName().isEmpty()) packets.showBelowName(viewer, true); // hidden again by the next full refresh
        if (previous == null) {
            packets.create(viewer, target, next);
            state.put(target.getUniqueId(), next);
            return next;
        }
        if (!previous.equals(next)) {
            packets.update(viewer, target, previous, next);
            state.put(target.getUniqueId(), next);
        }
        return next;
    }

    public void clear(Player viewer) {
        ViewerNametagState state = tracker.get(viewer).orElse(null);
        if (state == null) {
            return;
        }
        if (viewer.isOnline()) {
            for (UUID targetId : state.all().keySet()) {
                packets.remove(viewer, targetId, Bukkit.getOfflinePlayer(targetId).getName());
            }
        }
        state.all().clear();
        if (viewer.isOnline()) packets.showBelowName(viewer, false);
    }

    public void handleQuit(Player player) {
        clear(player);
        tracker.remove(player);
        LunarOwnNametag.forget(player);
        packets.forgetViewer(player.getUniqueId());
        UUID left = player.getUniqueId();
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            removePair(viewer, left);
        }
    }

    private void removePair(Player viewer, UUID targetId) {
        ViewerNametagState state = tracker.get(viewer).orElse(null);
        if (state == null) {
            return;
        }
        if (state.remove(targetId) != null && viewer.isOnline()) {
            packets.remove(viewer, targetId, Bukkit.getOfflinePlayer(targetId).getName());
        }
    }

    private void startTask() {
        if (task != null) {
            task.cancel();
        }
        task = new NametagUpdateTask(this).runTaskTimer(
                Cobalt.getInstance(),
                NametagUpdateTask.PERIOD_TICKS,
                NametagUpdateTask.PERIOD_TICKS
        );
    }
}