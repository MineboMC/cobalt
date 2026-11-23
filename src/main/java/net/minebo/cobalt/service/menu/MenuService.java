package net.minebo.cobalt.service.menu;

import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.CService;
import net.minebo.cobalt.service.menu.construct.Menu;
import net.minebo.cobalt.service.menu.construct.MenuHolder;
import net.minebo.cobalt.service.menu.listener.ButtonListener;
import net.minebo.cobalt.service.menu.listener.MenuListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class MenuService extends CService {

    @Override
    public String getName() {
        return "Menus";
    }

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(new ButtonListener(), Cobalt.getInstance());
        Bukkit.getPluginManager().registerEvents(new MenuListener(), Cobalt.getInstance());
    }

    @Override
    public void onDisable() {
        // Closing runs each menu's cleanup, so tasks stop and game modes are restored.
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (getOpenMenu(player) != null) {
                player.closeInventory();
            }
        }
    }

    /** The Cobalt menu the player is looking at, or null. */
    public static Menu getOpenMenu(Player player) {
        return MenuHolder.menuOf(player.getOpenInventory().getTopInventory());
    }

    /** Rebuilds and redraws the menu, but only if it is the one the player is actually looking at. */
    public static void updateMenu(Player player, Menu menu) {
        if (player == null || menu == null) return;
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(Cobalt.getInstance(), () -> updateMenu(player, menu));
            return;
        }

        MenuHolder holder = MenuHolder.of(player.getOpenInventory().getTopInventory());
        if (holder == null || holder.getMenu() != menu) return;

        menu.rebuild(player);
        holder.paint();
    }
}
