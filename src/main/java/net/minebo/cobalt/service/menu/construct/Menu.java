package net.minebo.cobalt.service.menu.construct;

import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.menu.MenuService;
import net.minebo.cobalt.util.Coloring;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class Menu {
    public String title;
    public Integer size;
    public final Map<Integer, Button> buttons = new ConcurrentHashMap<>();
    public boolean autoUpdate = false;
    public long autoUpdateInterval = 20L;
    public boolean updateAfterClick = true;
    public boolean nonCancelling = false;
    private InventoryType type = InventoryType.CHEST;
    public final Map<Integer, SlotAccess> slotAccess = new ConcurrentHashMap<>();
    private final Map<UUID, GameMode> originalModes = new HashMap<>();
    private final Map<UUID, Menu> previousMenus = new HashMap<>();

    // Latest async open per player, so a slow load can't open over a newer menu.
    private static final Map<UUID, Object> pendingOpens = new ConcurrentHashMap<>();

    public Menu() {
        this.title = "Default Title";
        this.size = 9;
    }

    /** Accepts MiniMessage and legacy (&) colors. */
    public Menu setTitle(String title) {
        this.title = title;
        return this;
    }

    public Menu setSize(Integer size) {
        this.size = type == InventoryType.CHEST ? size : type.getDefaultSize();
        return this;
    }

    public InventoryType getType() {
        return type;
    }

    public Menu setType(InventoryType type) {
        Objects.requireNonNull(type, "Inventory type cannot be null");
        if (!type.isCreatable()) {
            throw new IllegalArgumentException("Cannot create a menu of type " + type);
        }
        this.type = type;
        this.size = type.getDefaultSize();
        return this;
    }

    public int getSize() {
        return type == InventoryType.CHEST ? normalizeChestSize(size) : type.getDefaultSize();
    }

    /** A null button clears the slot. */
    public Menu setButton(Integer slot, Button button) {
        if (button == null) {
            buttons.remove(slot);
        } else {
            buttons.put(slot, button);
        }
        return this;
    }

    public Menu fillEmpty(Material material, Boolean hideName) {
        Button filler = hideName ? new Button().setMaterial(material).setName(" ") : new Button().setMaterial(material);
        for (int i = 0; i < getSize(); i++) {
            buttons.putIfAbsent(i, filler);
        }
        return this;
    }

    public Menu setAutoUpdate(boolean autoUpdate) {
        this.autoUpdate = autoUpdate;
        return this;
    }

    /** Ticks between auto-updates, lower it for smoother animations. */
    public Menu setAutoUpdateInterval(long ticks) {
        this.autoUpdateInterval = Math.max(1L, ticks);
        return this;
    }

    public Menu setUpdateAfterClick(boolean updateAfterClick) {
        this.updateAfterClick = updateAfterClick;
        return this;
    }

    public Menu setNoncancellingInventory(boolean nonCancelling) {
        this.nonCancelling = nonCancelling;
        return this;
    }

    /** Lets players place and/or take items in these slots. Buttons on them are ignored. */
    public Menu setSlotAccess(SlotAccess access, int... slots) {
        for (int slot : slots) {
            slotAccess.put(slot, access);
        }
        return this;
    }

    public Menu setSlotAccess(SlotAccess access, Collection<Integer> slots) {
        slots.forEach(slot -> slotAccess.put(slot, access));
        return this;
    }

    /** What players may do in the slot, null when it's locked (a button or filler). */
    public SlotAccess getSlotAccess(int slot) {
        SlotAccess access = slotAccess.get(slot);
        if (access != null) return access;
        return nonCancelling && !buttons.containsKey(slot) ? SlotAccess.OPEN : null;
    }

    /** Override to limit which items go into an open or input slot. */
    public boolean canPlace(Player player, int slot, ItemStack item) {
        return true;
    }

    /** Called the tick after a player changes items in open, input or output slots. */
    public void onSlotsChanged(Player player) {
    }

    /** The inventory this menu is showing to the player, or null if it isn't open for them. */
    public Inventory getInventory(Player player) {
        MenuHolder holder = MenuHolder.of(player.getOpenInventory().getTopInventory());
        return holder != null && holder.getMenu() == this ? holder.getInventory() : null;
    }

    public Menu clearButtons() {
        buttons.clear();
        return this;
    }

    // Dynamic menus override this to repopulate their buttons on every update.
    public void rebuild(Player player) {
    }

    public void refresh(Player player) {
        MenuService.updateMenu(player, this);
    }

    public int getSlot(int x, int y) {
        int width = switch (type) {
            case DISPENSER, DROPPER, CRAFTER -> 3;
            case HOPPER -> 5;
            default -> 9;
        };
        return y * width + x;
    }

    /**
     * Runs before the menu is shown, but not on page changes or refreshes. Return a future to load data
     * off the main thread; the menu opens once it completes. Null opens right away.
     */
    public CompletableFuture<?> load(Player player) {
        return null;
    }

    public void openMenu(Player player) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(Cobalt.getInstance(), () -> openMenu(player));
            return;
        }
        if (!player.isOnline()) return;

        UUID id = player.getUniqueId();
        Inventory before = player.getOpenInventory().getTopInventory();
        CompletableFuture<?> loading = MenuHolder.menuOf(before) == this ? null : load(player);

        if (loading == null) {
            pendingOpens.remove(id);
            show(player);
            return;
        }

        Object request = new Object();
        pendingOpens.put(id, request);
        loading.whenComplete((result, error) -> Bukkit.getScheduler().runTask(Cobalt.getInstance(), () -> {
            // Skip if a newer open replaced this one or the player moved on to another inventory.
            if (!pendingOpens.remove(id, request) || !player.isOnline()
                    || !Objects.equals(player.getOpenInventory().getTopInventory(), before)) {
                return;
            }
            if (error != null) {
                Cobalt.getInstance().getLogger().log(Level.SEVERE, "Could not load menu " + getClass().getSimpleName(), error);
                player.sendMessage(Coloring.toComponent("<red>Couldn't load this menu, try again."));
                return;
            }
            show(player);
        }));
    }

    private void show(Player player) {
        rebuild(player);

        // Reopening the menu that is already showing (like a page change) redraws in place, so the cursor stays put.
        MenuHolder current = MenuHolder.of(player.getOpenInventory().getTopInventory());
        if (current != null && current.getMenu() == this && current.fits(getSize(), type, title)) {
            current.paint();
            current.startTicking(player);
            return;
        }

        MenuHolder holder = new MenuHolder(this, title);
        Component component = Coloring.toComponent(title);
        Inventory inv = type == InventoryType.CHEST
                ? Bukkit.createInventory(holder, getSize(), component)
                : Bukkit.createInventory(holder, type, component);
        holder.setInventory(inv);
        this.size = inv.getSize();
        holder.paint();

        player.openInventory(inv);
        // Another plugin can cancel or redirect the open.
        if (MenuHolder.of(player.getOpenInventory().getTopInventory()) != holder) return;

        // Creative players could clone items out of slots they can touch. Switched after opening,
        // otherwise closing the previous menu would restore the old mode over it.
        if ((nonCancelling || !slotAccess.isEmpty()) && player.getGameMode() != GameMode.SURVIVAL) {
            originalModes.put(player.getUniqueId(), player.getGameMode());
            player.setGameMode(GameMode.SURVIVAL);
        }

        onOpen(player);
        holder.startTicking(player);
    }

    /** Called when the menu opens in a new window, not on page changes or refreshes. */
    public void onOpen(Player player) {
    }

    /** Opens this menu over the one the player has open, so {@link #openPrevious} can return to it. */
    public void openSubMenu(Player player) {
        Menu current = MenuHolder.menuOf(player.getOpenInventory().getTopInventory());
        if (current != null && current != this) {
            previousMenus.put(player.getUniqueId(), current);
        }
        openMenu(player);
    }

    public boolean hasPrevious(Player player) {
        return previousMenus.containsKey(player.getUniqueId());
    }

    /** Reopens the menu this one was opened from, returns false if there is none. */
    public boolean openPrevious(Player player) {
        Menu previous = previousMenus.remove(player.getUniqueId());
        if (previous == null) return false;
        previous.openMenu(player);
        return true;
    }

    /** Defers the switch until the current click and its redraw finish. */
    public void openMenuLater(Player player) {
        Bukkit.getScheduler().runTask(Cobalt.getInstance(), () -> openMenu(player));
    }

    /**
     * Called when the player closes this menu, override to react but call super. Items left in open
     * and input slots go back to the player, take them out first to keep them.
     */
    public void closeMenu(Player player) {
        Inventory inventory = getInventory(player);
        if (inventory != null) {
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                SlotAccess access = getSlotAccess(slot);
                ItemStack item = inventory.getItem(slot);
                if (access == null || access == SlotAccess.OUTPUT || item == null) continue;

                inventory.setItem(slot, null);
                player.getInventory().addItem(item).values()
                        .forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            }
        }

        GameMode original = originalModes.remove(player.getUniqueId());
        if (original != null) {
            player.setGameMode(original);
        }
    }

    private int normalizeChestSize(int raw) {
        int clamped = Math.max(9, Math.min(54, raw));
        int rem = clamped % 9;
        return rem == 0 ? clamped : (clamped + (9 - rem));
    }
}
