package net.minebo.cobalt.service.reboot.provider;

import lombok.RequiredArgsConstructor;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.minebo.cobalt.service.bossbar.BossBarProvider;
import net.minebo.cobalt.service.reboot.RebootService;
import net.minebo.cobalt.service.scheduler.TimeFormat;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public final class RebootBossBarProvider implements BossBarProvider {

    private final RebootService service;

    @Override
    public Component getTitle(Player player) {
        long remaining = Math.max(0L, service.getTimeUntilReboot());
        // Unrounded: TimeFormat.auto shows tenths under a minute, and rounding up to whole
        // seconds made the decimal a permanent ".0" that looked frozen.
        return Coloring.toComponent("<#FF6347><bold>Server Reboot</bold> in <white>" + TimeFormat.auto(remaining));
    }

    @Override
    public float getHealth(Player player) {
        return (float) Math.max(0L, service.getTimeUntilReboot()) / RebootService.BOSSBAR_WINDOW;
    }

    @Override
    public BossBar.Color getColor(Player player) {
        return BossBar.Color.RED;
    }
}
