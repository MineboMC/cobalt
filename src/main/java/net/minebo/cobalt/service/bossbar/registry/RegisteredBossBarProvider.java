package net.minebo.cobalt.service.bossbar.registry;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.bossbar.BossBarProvider;

@RequiredArgsConstructor
@Getter
@Accessors(fluent = true)
public final class RegisteredBossBarProvider {

    private final BossBarProvider provider;
    private final int weight;

}