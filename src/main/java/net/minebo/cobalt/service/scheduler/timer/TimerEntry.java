package net.minebo.cobalt.service.scheduler.timer;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.util.UUID;

@Accessors(fluent = true)
public record TimerEntry(String timerId, UUID playerId, long expireAt, boolean global) {

    public long remainingMillis() {
        return Math.max(0L, expireAt - System.currentTimeMillis());
    }

    public boolean expired() {
        return System.currentTimeMillis() >= expireAt;
    }
}