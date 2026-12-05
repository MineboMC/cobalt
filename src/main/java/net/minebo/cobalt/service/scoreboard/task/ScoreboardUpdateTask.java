package net.minebo.cobalt.service.scoreboard.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.scoreboard.ScoreboardService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class ScoreboardUpdateTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 2L;

    private final ScoreboardService service;

    @Override
    public void run() {
        service.refreshAll();
    }
}