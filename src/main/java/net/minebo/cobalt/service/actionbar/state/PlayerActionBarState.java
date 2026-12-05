package net.minebo.cobalt.service.actionbar.state;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.kyori.adventure.text.Component;

import java.util.UUID;

@RequiredArgsConstructor
@Accessors(fluent = true)
public final class PlayerActionBarState {

    @Getter
    private final UUID playerId;

    @Getter
    private Component lastSent;
    @Getter
    private long lastSentAt;

    private Component temporary;
    private long temporaryUntil;

    public void markSent(Component component, long now) {
        this.lastSent = component;
        this.lastSentAt = now;
    }

    public boolean isShowing() {
        return lastSent != null;
    }

    public void setTemporary(Component component, long until) {
        this.temporary = component;
        this.temporaryUntil = until;
    }

    public void clearTemporary() {
        this.temporary = null;
        this.temporaryUntil = 0L;
    }

    /** The temporary message if it hasn't expired yet, clearing it once it has. */
    public Component activeTemporary(long now) {
        if (temporary != null && now >= temporaryUntil) {
            clearTemporary();
        }
        return temporary;
    }
}
