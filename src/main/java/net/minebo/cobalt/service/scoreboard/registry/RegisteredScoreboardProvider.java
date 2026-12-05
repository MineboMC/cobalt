package net.minebo.cobalt.service.scoreboard.registry;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.scoreboard.ScoreboardProvider;

@RequiredArgsConstructor
@Getter
@Accessors(fluent = true)
public final class RegisteredScoreboardProvider {

    private final ScoreboardProvider provider;
    private final int weight;

}