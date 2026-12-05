package net.minebo.cobalt.service.nametag.state;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.nametag.Nametag;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RequiredArgsConstructor
@Accessors(fluent = true)
public final class ViewerNametagState {

    @Getter
    private final UUID viewerId;
    private final Map<UUID, Nametag> sent = new ConcurrentHashMap<>();

    public Nametag get(UUID targetId) {
        return sent.get(targetId);
    }

    public void put(UUID targetId, Nametag nametag) {
        sent.put(targetId, nametag);
    }

    public Nametag remove(UUID targetId) {
        return sent.remove(targetId);
    }

    public Map<UUID, Nametag> all() {
        return sent;
    }
}