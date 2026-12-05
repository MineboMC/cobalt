package net.minebo.cobalt.service.visibility.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.visibility.VisibilityService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class VisibilityUpdateTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 20L;

    private final VisibilityService service;

    @Override
    public void run() {
        service.refreshAll();
    }
}
