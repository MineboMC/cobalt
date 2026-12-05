package net.minebo.cobalt.service.scheduler.cooldown;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
@Accessors(fluent = true)
public final class CooldownEntry {

    private final UUID playerId;
    private final String cooldownId;
    private final long expireAt;

    public long remainingMillis() {
        return Math.max(0L, expireAt - System.currentTimeMillis());
    }

    public boolean expired() {
        return System.currentTimeMillis() >= expireAt;
    }
}