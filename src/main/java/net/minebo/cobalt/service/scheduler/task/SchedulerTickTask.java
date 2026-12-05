package net.minebo.cobalt.service.scheduler.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.scheduler.SchedulerService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class SchedulerTickTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 1L;

    private final SchedulerService service;

    @Override
    public void run() {
        service.tick();
    }
}