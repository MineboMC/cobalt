package net.minebo.cobalt.service.bossbar.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.bossbar.BossBarService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class BossBarUpdateTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 5L;

    private final BossBarService service;

    @Override
    public void run() {
        service.refreshAll();
    }
}