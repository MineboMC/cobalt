package net.minebo.cobalt.service.nametag.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.nametag.NametagService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class NametagUpdateTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 10L; // every pair of players is checked, twice a second is plenty for name colors and stats

    private final NametagService service;

    @Override
    public void run() {
        service.refreshAll();
    }
}