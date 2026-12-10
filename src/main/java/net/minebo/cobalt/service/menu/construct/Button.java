package net.minebo.cobalt.service.menu.construct;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionType;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class Button {

    public Supplier<String> name;
    public Supplier<List<String>> lines;
    public Supplier<Material> material;
    public Supplier<Integer> amount;
    private final HashMap<ClickType, List<Consumer<Player>>> clickActions;

    public Supplier<PotionType> potionType;
    public Supplier<UUID> skullOwner;
    public Supplier<Boolean> glow;

    @Getter
    private long animationInterval = 0;

    public Button() {
        this.name = () -> "";
        this.lines = ArrayList::new;
        this.material = () -> Material.BOOK;
        this.amount = () -> 1;
        this.clickActions = new HashMap<>();

        this.potionType = () -> null;
        this.skullOwner = () -> null;
        this.glow = () -> false;
    }

    public Button setName(String name) {
        this.name = () -> name;
        return this;
    }

    public Button setName(Supplier<String> nameSupplier) {
        this.name = nameSupplier;
        return this;
    }

    public Button setLines(String... dynamicLines) {
        this.lines = () -> Arrays.asList(dynamicLines);
        return this;
    }

    public Button setLines(Supplier<List<String>> linesSupplier) {
        this.lines = linesSupplier;
        return this;
    }

    public Button setMaterial(Material material) {
        this.material = () -> material;
        return this;
    }

    public Button setMaterial(Supplier<Material> materialSupplier) {
        this.material = materialSupplier;
        return this;
    }

    public Button setAmount(Integer amount) {
        this.amount = () -> amount;
        return this;
    }

    public Button setAmount(Supplier<Integer> amountSupplier) {
        this.amount = amountSupplier;
        return this;
    }

    public Button setSkullOwner(UUID uuid) {
        this.skullOwner = () -> uuid;
        return this;
    }

    public Button setSkullOwner(Supplier<UUID> skullOwnerSupplier) {
        this.skullOwner = skullOwnerSupplier;
        return this;
    }

    public Button addClickAction(ClickType clickType, Consumer<Player> clickAction) {
        clickActions.computeIfAbsent(clickType, k -> new ArrayList<>()).add(clickAction);
        return this;
    }

    /** Any click, left or right, shift or not. */
    public Button onClick(Consumer<Player> action) {
        onLeft(action);
        onRight(action);
        return this;
    }

    /** Left click, with or without shift. */
    public Button onLeft(Consumer<Player> action) {
        addClickAction(ClickType.LEFT, action);
        addClickAction(ClickType.SHIFT_LEFT, action);
        return this;
    }

    /** Right click, with or without shift. */
    public Button onRight(Consumer<Player> action) {
        addClickAction(ClickType.RIGHT, action);
        addClickAction(ClickType.SHIFT_RIGHT, action);
        return this;
    }

    /** The enchanted shimmer, to mark what's selected or worn. */
    public Button setGlow(boolean glow) {
        this.glow = () -> glow;
        return this;
    }

    public Button setGlow(Supplier<Boolean> glow) {
        this.glow = glow;
        return this;
    }

    /** For moving between menus and other harmless clicks. */
    public static void playNeutral(Player player) {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
    }

    /** When something saved or changed. */
    public static void playSuccess(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 2f);
    }

    /** When a click can't do anything, like a locked item or bad input. */
    public static void playFail(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_GRASS_HIT, 1f, 0.1f);
    }

    public Button setPotionType(PotionType potionType) {
        this.potionType = () -> potionType;
        return this;
    }

    public Button setPotionType(Supplier<PotionType> potionType) {
        this.potionType = potionType;
        return this;
    }

    /**
     * Redraws just this button every {@code ticks}, without rebuilding the menu. Put the changing
     * parts in suppliers, {@link #frame} picks the current value.
     */
    public Button animate(long ticks) {
        this.animationInterval = Math.max(1L, ticks);
        return this;
    }

    /**
     * The value to show right now when cycling through values every {@code ticks}. Based on the
     * server tick, so frames keep going even when a menu rebuilds its buttons.
     */
    @SafeVarargs
    public static <T> T frame(long ticks, T... values) {
        return frame(ticks, Arrays.asList(values));
    }

    public static <T> T frame(long ticks, List<T> values) {
        long frame = Bukkit.getCurrentTick() / Math.max(1L, ticks);
        return values.get((int) (frame % values.size()));
    }

    public Boolean shouldCancel(Player player, ClickType clickType) {
        return true;
    }

    public ItemStack build() {
        Material mat = material.get();
        ItemStack item = new ItemStack(mat, (amount.get() > 0) ? amount.get() : 1);
        ItemMeta meta = item.getItemMeta();

        if (meta instanceof PotionMeta potionMeta) {
            PotionType type = this.potionType.get();
            if (type != null) {
                potionMeta.setBasePotionType(type);
            }
        }

        if (meta instanceof SkullMeta skullMeta && mat == Material.PLAYER_HEAD) {
            UUID owner = this.skullOwner.get();
            if (owner != null) {
                skullMeta.setOwningPlayer(Bukkit.getOfflinePlayer(owner));
            }
        }

        if (meta != null) {
            // Components rather than legacy strings so tags like <head> and <sprite> survive
            meta.displayName(text(name.get()));
            meta.lore(lines.get().stream().map(Button::text).toList());
            if (Boolean.TRUE.equals(glow.get())) meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
        }

        return item;
    }

    private static Component text(String miniMessage) {
        return Coloring.toComponent(miniMessage).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public void onClick(ClickType clickType, Player player) {
        List<Consumer<Player>> actions = clickActions.get(clickType);
        if (actions != null) {
            for (Consumer<Player> action : actions) {
                action.accept(player);
            }
        }
    }
}