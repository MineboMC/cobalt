package net.minebo.cobalt.service.visibility.registry;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.visibility.VisibilityProvider;

@RequiredArgsConstructor
@Getter
@Accessors(fluent = true)
public final class RegisteredVisibilityProvider {

    private final VisibilityProvider provider;
    private final int weight;

}
