package net.minebo.cobalt.service.scoreboard.listener;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.scoreboard.ScoreboardService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@RequiredArgsConstructor
public final class ScoreboardListener implements Listener {

    private final ScoreboardService service;

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(Cobalt.getInstance(), () -> {
            if (player.isOnline()) {
                service.refresh(player);
            }
        }, 2L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        service.handleQuit(event.getPlayer());
    }
}