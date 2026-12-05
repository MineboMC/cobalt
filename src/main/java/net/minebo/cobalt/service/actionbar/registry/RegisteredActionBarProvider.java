package net.minebo.cobalt.service.actionbar.registry;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.actionbar.ActionBarProvider;

@RequiredArgsConstructor
@Getter
@Accessors(fluent = true)
public final class RegisteredActionBarProvider {

    private final ActionBarProvider provider;
    private final int weight;

}
