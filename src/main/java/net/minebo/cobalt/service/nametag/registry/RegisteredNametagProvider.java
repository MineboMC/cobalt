package net.minebo.cobalt.service.nametag.registry;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.nametag.NametagProvider;

@RequiredArgsConstructor
@Getter
@Accessors(fluent = true)
public final class RegisteredNametagProvider {

    private final NametagProvider provider;
    private final int weight;

}