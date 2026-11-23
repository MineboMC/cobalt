package net.minebo.cobalt.service.menu.listener;

import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.menu.MenuService;
import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import net.minebo.cobalt.service.menu.construct.MenuHolder;
import net.minebo.cobalt.service.menu.construct.SlotAccess;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class ButtonListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Inventory topInventory = event.getView().getTopInventory();
        Menu menu = MenuHolder.menuOf(topInventory);
        if (menu == null || event.getClickedInventory() == null) return;

        // Double-clicking gathers matching items from both inventories, including locked menu slots.
        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            if (matchesLockedSlot(menu, topInventory, event.getCursor())) {
                event.setCancelled(true);
            } else {
                slotsChanged(player, menu);
            }
            return;
        }

        if (event.getRawSlot() >= topInventory.getSize()) {
            handleBottomClick(event, player, menu, topInventory);
            return;
        }

        int slot = event.getSlot();
        SlotAccess access = menu.getSlotAccess(slot);
        if (access != null) {
            handleSlotClick(event, player, menu, access);
            return;
        }

        Button button = menu.buttons.get(slot);
        if (button == null) {
            event.setCancelled(true);
            return;
        }

        ClickType clickType = event.getClick();

        boolean shouldCancel = button.shouldCancel(player, clickType);
        event.setCancelled(shouldCancel);

        button.onClick(clickType, player);

        // Skipped automatically when the click opened a different menu.
        if (menu.updateAfterClick) {
            MenuService.updateMenu(player, menu);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Inventory topInventory = event.getView().getTopInventory();
        Menu menu = MenuHolder.menuOf(topInventory);
        if (menu == null) return;

        boolean touchesMenu = false;
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= topInventory.getSize()) continue;

            SlotAccess access = menu.getSlotAccess(rawSlot);
            if (access == null || !access.canPlace() || !menu.canPlace(player, rawSlot, event.getOldCursor())) {
                event.setCancelled(true);
                return;
            }
            touchesMenu = true;
        }

        if (touchesMenu) slotsChanged(player, menu);
    }

    private void handleSlotClick(InventoryClickEvent event, Player player, Menu menu, SlotAccess access) {
        ItemStack current = event.getCurrentItem();
        boolean slotEmpty = current == null || current.getType().isAir();
        // The swap key (F) swaps with the offhand instead of a hotbar slot.
        ItemStack hotbarItem = event.getClick() == ClickType.SWAP_OFFHAND
                ? player.getInventory().getItemInOffHand()
                : event.getHotbarButton() >= 0 ? player.getInventory().getItem(event.getHotbarButton()) : null;
        boolean hotbarEmpty = hotbarItem == null || hotbarItem.getType().isAir();

        boolean takes = switch (event.getAction()) {
            case PICKUP_ALL, PICKUP_HALF, PICKUP_ONE, PICKUP_SOME, MOVE_TO_OTHER_INVENTORY,
                 DROP_ALL_SLOT, DROP_ONE_SLOT, SWAP_WITH_CURSOR -> true;
            case HOTBAR_SWAP -> !slotEmpty;
            default -> false;
        };
        ItemStack placed = switch (event.getAction()) {
            case PLACE_ALL, PLACE_ONE, PLACE_SOME, SWAP_WITH_CURSOR -> event.getCursor();
            case HOTBAR_SWAP -> hotbarEmpty ? null : hotbarItem;
            default -> null;
        };
        boolean known = takes || placed != null || event.getAction() == InventoryAction.HOTBAR_SWAP;

        boolean allowed = known
                && (!takes || access.canTake())
                && (placed == null || (access.canPlace() && menu.canPlace(player, event.getSlot(), placed)));

        if (!allowed) {
            event.setCancelled(true);
            return;
        }
        slotsChanged(player, menu);
    }

    // Players can still manage their own inventory, but shift-clicks only go into slots that accept items.
    private void handleBottomClick(InventoryClickEvent event, Player player, Menu menu, Inventory topInventory) {
        if (event.getAction() != InventoryAction.MOVE_TO_OTHER_INVENTORY) return;

        event.setCancelled(true);
        ItemStack moving = event.getCurrentItem();
        if (moving == null || moving.getType().isAir()) return;

        ItemStack leftover = moveIntoMenu(player, menu, topInventory, moving.clone());
        if (leftover == null || leftover.getAmount() != moving.getAmount()) {
            event.setCurrentItem(leftover);
            slotsChanged(player, menu);
        }
    }

    private ItemStack moveIntoMenu(Player player, Menu menu, Inventory topInventory, ItemStack item) {
        for (boolean mergeOnly : new boolean[]{true, false}) {
            for (int slot = 0; slot < topInventory.getSize() && item.getAmount() > 0; slot++) {
                SlotAccess access = menu.getSlotAccess(slot);
                if (access == null || !access.canPlace() || !menu.canPlace(player, slot, item)) continue;

                ItemStack existing = topInventory.getItem(slot);
                if (mergeOnly && existing != null && existing.isSimilar(item)) {
                    int moved = Math.min(item.getAmount(), existing.getMaxStackSize() - existing.getAmount());
                    if (moved <= 0) continue;
                    existing.setAmount(existing.getAmount() + moved);
                    topInventory.setItem(slot, existing);
                    item.setAmount(item.getAmount() - moved);
                } else if (!mergeOnly && existing == null) {
                    topInventory.setItem(slot, item.clone());
                    item.setAmount(0);
                }
            }
        }
        return item.getAmount() > 0 ? item : null;
    }

    private boolean matchesLockedSlot(Menu menu, Inventory topInventory, ItemStack item) {
        if (item == null || item.getType().isAir()) return false;

        for (int slot = 0; slot < topInventory.getSize(); slot++) {
            SlotAccess access = menu.getSlotAccess(slot);
            if ((access == null || !access.canTake()) && item.isSimilar(topInventory.getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    // Runs after the click has actually moved the items.
    private void slotsChanged(Player player, Menu menu) {
        Bukkit.getScheduler().runTask(Cobalt.getInstance(), () -> {
            if (MenuService.getOpenMenu(player) != menu) return;
            menu.onSlotsChanged(player);
            if (menu.updateAfterClick) MenuService.updateMenu(player, menu);
        });
    }
}
