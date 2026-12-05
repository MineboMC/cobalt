package net.minebo.cobalt.service.npc.task;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.npc.NpcService;
import org.bukkit.scheduler.BukkitRunnable;

@RequiredArgsConstructor
public final class NpcTickTask extends BukkitRunnable {

    public static final long PERIOD_TICKS = 1L;

    private final NpcService service;

    @Override
    public void run() {
        service.tickViewers();
    }
}