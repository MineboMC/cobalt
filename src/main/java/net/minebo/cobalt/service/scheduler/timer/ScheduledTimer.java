package net.minebo.cobalt.service.scheduler.timer;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minebo.cobalt.service.scheduler.SchedulerService;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

@Getter
@Accessors(fluent = true)
public abstract class ScheduledTimer implements Listener {

    private SchedulerService scheduler;

    public abstract String getId();

    public boolean isGlobal() {
        return false;
    }

    public void onStart(Player player) {
    }

    public void onTick(Player player, long remainingMillis) {
    }

    public void onComplete(Player player) {
    }

    public void onCancel(Player player) {
    }

    public void attach(SchedulerService scheduler) {
        this.scheduler = scheduler;
    }
}