package net.minebo.cobalt.service.actionbar.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.actionbar.ActionBarService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class ActionBarUpdateTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 1L;

    private final ActionBarService service;

    @Override
    public void run() {
        service.refreshAll();
    }
}
