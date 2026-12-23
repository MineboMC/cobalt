package net.minebo.cobalt.service.visibility.state;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Which targets each viewer currently has hidden by this service. */
public final class VisibilityTracker {

    private final Map<UUID, Set<UUID>> hidden = new ConcurrentHashMap<>();

    public boolean isHidden(UUID viewer, UUID target) {
        Set<UUID> targets = hidden.get(viewer);
        return targets != null && targets.contains(target);
    }

    public void setHidden(UUID viewer, UUID target, boolean hide) {
        if (hide) {
            hidden.computeIfAbsent(viewer, k -> ConcurrentHashMap.newKeySet()).add(target);
        } else {
            Set<UUID> targets = hidden.get(viewer);
            if (targets != null) {
                targets.remove(target);
            }
        }
    }

    public Set<UUID> hiddenFrom(UUID viewer) {
        Set<UUID> targets = hidden.get(viewer);
        return targets == null ? Set.of() : Set.copyOf(targets);
    }

    public Map<UUID, Set<UUID>> snapshot() {
        return Map.copyOf(hidden);
    }

    /**
     * Drops the player as a viewer and as a target. When a hidden player quits, the server forgets
     * they were hidden from everyone, so keeping those entries would skip hiding them again on rejoin.
     */
    public void removePlayer(UUID player) {
        hidden.remove(player);
        hidden.values().forEach(targets -> targets.remove(player));
    }

    public void clear() {
        hidden.clear();
    }
}
