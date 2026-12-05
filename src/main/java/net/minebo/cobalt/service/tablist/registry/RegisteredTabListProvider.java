package net.minebo.cobalt.service.tablist.registry;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.tablist.TabListProvider;

@RequiredArgsConstructor
@Getter
@Accessors(fluent = true)
public final class RegisteredTabListProvider {

    private final TabListProvider provider;
    private final int weight;

}