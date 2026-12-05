package net.minebo.cobalt.service.npc;

import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class NpcSkin {

    private final String value;
    private final String signature;
    private final String sourceName;

    public NpcSkin(String value, String signature, String sourceName) {
        this.value = value == null ? "" : value;
        this.signature = signature == null ? "" : signature;
        this.sourceName = sourceName == null ? "" : sourceName;
    }

    public boolean isEmpty() { return value.isEmpty(); }
}