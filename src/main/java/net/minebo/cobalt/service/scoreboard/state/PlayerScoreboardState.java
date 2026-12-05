package net.minebo.cobalt.service.scoreboard.state;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Accessors(fluent = true)
public final class PlayerScoreboardState {

    public static final int MAX_LINES = 15;
    public static final String OBJECTIVE = "cobalt_sb";

    @Getter
    private final UUID playerId;
    private boolean created;
    @Getter
    private Component title = Component.empty();
    private final List<Component> lines = new ArrayList<>();

    public boolean isCreated() {
        return created;
    }

    public void setCreated(boolean created) {
        this.created = created;
    }

    public void setTitle(Component title) {
        this.title = title == null ? Component.empty() : title;
    }

    public List<Component> lines() {
        return Collections.unmodifiableList(lines);
    }

    public void setLines(List<Component> next) {
        lines.clear();
        if (next != null) {
            lines.addAll(next);
        }
    }

    public boolean titleEquals(Component other) {
        return title.equals(other == null ? Component.empty() : other);
    }

    public boolean linesEqual(List<Component> other) {
        if (other == null) {
            return lines.isEmpty();
        }
        return lines.equals(other);
    }
}