package net.minebo.cobalt.service.menu.impl.button;

import net.minebo.cobalt.service.menu.MenuService;
import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import org.bukkit.Material;

public class BackButton extends Button {

    /** Goes back to whichever menu this one was opened from with {@link Menu#openSubMenu}, or closes. */
    public BackButton() {
        style();
        onClick(player -> {
            Menu current = MenuService.getOpenMenu(player);
            if (current == null || !current.openPrevious(player)) {
                player.closeInventory();
            }
        });
    }

    /** Always goes back to the given menu. */
    public BackButton(Menu menu) {
        style();
        onClick(menu::openMenu);
    }

    private void style() {
        setName("<red>Back");
        setLines("<gray>Click to go back.");
        setMaterial(Material.RED_DYE);
    }

}
