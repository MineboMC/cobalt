package net.minebo.cobalt.service.actionbar.listener;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.service.actionbar.ActionBarService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

@RequiredArgsConstructor
public final class ActionBarListener implements Listener {

    private final ActionBarService service;

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        service.handleQuit(event.getPlayer());
    }
}
