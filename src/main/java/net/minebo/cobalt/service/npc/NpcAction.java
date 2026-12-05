package net.minebo.cobalt.service.npc;

import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class NpcAction {

    private final NpcActionType type;
    private final String value;

    public NpcAction(NpcActionType type, String value) {
        this.type = type;
        this.value = value == null ? "" : value;
    }

}