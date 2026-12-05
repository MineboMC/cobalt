package net.minebo.cobalt.service.reboot.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.reboot.RebootService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class RebootTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 20L;

    private final RebootService service;

    @Override
    public void run() {
        service.tick();
    }
}
