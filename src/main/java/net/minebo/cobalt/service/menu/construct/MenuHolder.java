package net.minebo.cobalt.service.menu.construct;

import lombok.Getter;
import net.minebo.cobalt.Cobalt;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;

/**
 * One open menu window. Ties the inventory to the menu that drew it, so updates and clicks never
 * reach the wrong menu, and owns that window's update ticker.
 */
public final class MenuHolder implements InventoryHolder {

    @Getter
    private final Menu menu;
    private final String title;
    private Inventory inventory;
    private Set<Integer> buttonSlots = new HashSet<>();
    private BukkitTask ticker;

    MenuHolder(Menu menu, String title) {
        this.menu = menu;
        this.title = title;
    }

    public static MenuHolder of(Inventory inventory) {
        return inventory != null && inventory.getHolder(false) instanceof MenuHolder holder ? holder : null;
    }

    public static Menu menuOf(Inventory inventory) {
        MenuHolder holder = of(inventory);
        return holder == null ? null : holder.menu;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    boolean fits(int size, InventoryType type, String title) {
        return inventory.getSize() == size && inventory.getType() == type && Objects.equals(this.title, title);
    }

    /**
     * Draws the menu's buttons, only touching slots that changed. Slots players can use keep
     * whatever is in them.
     */
    public void paint() {
        Set<Integer> painted = new HashSet<>();

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            Button button = menu.slotAccess.containsKey(slot) ? null : menu.buttons.get(slot);

            if (button != null) {
                painted.add(slot);
                draw(slot, button);
            } else if (menu.getSlotAccess(slot) != null) {
                // Only clear a button that used to be here, never a player's item.
                if (buttonSlots.contains(slot)) inventory.setItem(slot, null);
            } else if (inventory.getItem(slot) != null) {
                inventory.setItem(slot, null);
            }
        }

        buttonSlots = painted;
    }

    private void draw(int slot, Button button) {
        ItemStack item = button.build();
        if (!Objects.equals(item, inventory.getItem(slot))) {
            inventory.setItem(slot, item);
        }
    }

    /** Runs every tick while open: auto-updates on the menu's interval and animated buttons on theirs. */
    void startTicking(Player player) {
        if (ticker != null) return;

        ticker = Bukkit.getScheduler().runTaskTimer(Cobalt.getInstance(), () -> {
            if (!player.isOnline() || of(player.getOpenInventory().getTopInventory()) != this) {
                stopTicking();
                return;
            }

            try {
                long tick = Bukkit.getCurrentTick();
                if (menu.autoUpdate && tick % Math.max(1L, menu.autoUpdateInterval) == 0) {
                    menu.rebuild(player);
                    paint();
                    return;
                }

                for (int slot : buttonSlots) {
                    Button button = menu.buttons.get(slot);
                    if (button != null && button.getAnimationInterval() > 0 && tick % button.getAnimationInterval() == 0) {
                        draw(slot, button);
                    }
                }
            } catch (Exception error) {
                Cobalt.getInstance().getLogger().log(Level.SEVERE, "Menu update failed, stopping its updates", error);
                stopTicking();
            }
        }, 1L, 1L);
    }

    public void stopTicking() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
    }
}
