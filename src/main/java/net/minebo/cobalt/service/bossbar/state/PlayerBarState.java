package net.minebo.cobalt.service.bossbar.state;

import lombok.Getter;
import lombok.experimental.Accessors;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Getter
@Accessors(fluent = true)
public final class PlayerBarState {

    private final UUID playerId;
    private final UUID barId;
    private ShownBar shown;

    public PlayerBarState(UUID playerId) {
        this.playerId = playerId;
        this.barId = UUID.nameUUIDFromBytes(("cobalt-bossbar:" + playerId).getBytes(StandardCharsets.UTF_8));
    }

    public void setShown(ShownBar shown) {
        this.shown = shown;
    }

    public boolean isVisible() {
        return shown != null;
    }
}