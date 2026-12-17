package net.minebo.cobalt.service.reboot.provider;

import lombok.RequiredArgsConstructor;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.minebo.cobalt.service.bossbar.BossBarProvider;
import net.minebo.cobalt.service.reboot.RebootService;
import net.minebo.cobalt.service.scheduler.TimeFormat;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.entity.Player;

import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
public final class RebootBossBarProvider implements BossBarProvider {

    private final RebootService service;

    @Override
    public Component getTitle(Player player) {
        long remaining = Math.max(0L, service.getTimeUntilReboot());
        // Whole seconds only, no tenths: mm:ss under an hour, hh:mm:ss above it.
        String time = remaining >= TimeUnit.HOURS.toMillis(1)
                ? TimeFormat.hours(remaining)
                : TimeFormat.minutes(remaining);
        return Coloring.toComponent("<bold>Server Reboot</bold> <white>" + time);
    }

    @Override
    public float getHealth(Player player) {
        return (float) Math.max(0L, service.getTimeUntilReboot()) / RebootService.BOSSBAR_WINDOW;
    }

    @Override
    public BossBar.Color getColor(Player player) {
        long remaining = Math.max(0L, service.getTimeUntilReboot());
        if (remaining <= TimeUnit.MINUTES.toMillis(1)) {
            return BossBar.Color.RED;
        }
        if (remaining <= TimeUnit.MINUTES.toMillis(5)) {
            return BossBar.Color.YELLOW;
        }
        return BossBar.Color.BLUE;
    }

    @Override
    public BossBar.Overlay getOverlay(Player player) {
        return BossBar.Overlay.NOTCHED_20;
    }
}
