package net.minebo.cobalt.service.menu.listener;

import net.minebo.cobalt.service.menu.construct.MenuHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;

public class MenuListener implements Listener {

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        // Close the menu that owned this inventory, not whichever menu is registered for the player.
        MenuHolder holder = MenuHolder.of(event.getInventory());
        if (holder != null) {
            holder.stopTicking();
            holder.getMenu().closeMenu(player);
        }
    }

}
