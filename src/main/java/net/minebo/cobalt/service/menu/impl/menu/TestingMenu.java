package net.minebo.cobalt.service.menu.impl.menu;

import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import net.minebo.cobalt.service.menu.construct.SlotAccess;
import net.minebo.cobalt.service.menu.impl.button.BackButton;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

/** Shows off every menu feature, opened by /cobalt test. */
public class TestingMenu extends Menu {

    private static final List<Material> WOOL = List.of(Material.RED_WOOL, Material.YELLOW_WOOL, Material.LIME_WOOL, Material.LIGHT_BLUE_WOOL);

    public TestingMenu() {
        setTitle("<yellow>Testing Menu");
        setSize(27);
        setAutoUpdate(true);

        setButton(0, new Button()
                .setName("<yellow>Test Button")
                .setLines(() -> List.of(
                        "<green>Updating",
                        "<yellow>Button",
                        "<light_purple>Current System Millis: <white>" + System.currentTimeMillis())
                )
                .setMaterial(Material.BOOK)
                .setAmount(1)
                .addClickAction(ClickType.LEFT, player -> player.sendMessage(Coloring.translateColors("<green>Left Click test")))
                .addClickAction(ClickType.RIGHT, player -> player.sendMessage(Coloring.translateColors("<green>Right Click test")))
        );

        setButton(1, new Button()
                .animate(5)
                .setName("<gold>Animated")
                .setMaterial(() -> Button.frame(5, WOOL)));

        setButton(2, new Button()
                .setName("<aqua>Scrolling menu")
                .setLines("<gray>Opens with a short async load")
                .setMaterial(Material.COMPASS)
                .onClick(player -> new ScrollTest().openSubMenu(player)));

        setButton(3, new Button()
                .setName("<red>Confirm menu")
                .setMaterial(Material.TNT)
                .onClick(player -> new ConfirmMenu("Test", new Button().setName("<white>The thing").setMaterial(Material.DIAMOND),
                        List.of("<gray>Costs <gold>$100"),
                        p -> p.sendMessage(Coloring.toComponent("<green>Confirmed")),
                        p -> p.sendMessage(Coloring.toComponent("<red>Cancelled"))).openMenu(player)));

        setButton(9, new Button().setName("<green>Drop items in this row ➡").setMaterial(Material.HOPPER));
        setSlotAccess(SlotAccess.OPEN, 10, 11, 12, 13);
        setSlotAccess(SlotAccess.INPUT, 15);
        setSlotAccess(SlotAccess.OUTPUT, 17);
        setButton(16, new Button().setName("<gray>Input ⬅ / Output ➡").setMaterial(Material.ARROW));

        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, true);
    }

    // Moves whatever goes in the input slot over to the output slot once it's free.
    @Override
    public void onSlotsChanged(Player player) {
        var inventory = getInventory(player);
        ItemStack input = inventory.getItem(15);
        if (input != null && inventory.getItem(17) == null) {
            inventory.setItem(17, input);
            inventory.setItem(15, null);
        }
    }

    private static class ScrollTest extends ScrollingMenu {

        private List<Integer> numbers = List.of();

        ScrollTest() {
            setTitle("<aqua>Scrolling Menu");
            setSize(54);
        }

        @Override
        public CompletableFuture<?> load(Player player) {
            return CompletableFuture.runAsync(() -> numbers = IntStream.rangeClosed(1, 100).boxed().toList(),
                    CompletableFuture.delayedExecutor(1, java.util.concurrent.TimeUnit.SECONDS));
        }

        @Override
        public void rebuild(Player player) {
            clearButtons();
            setScrollContent(numbers, 0, 9, 5, number -> new Button()
                    .setName("<white>#" + number)
                    .setMaterial(Material.PAPER)
                    .setAmount(Math.min(64, number)));

            setButton(45, new BackButton());
            setButton(48, getScrollBackButton());
            setButton(50, getScrollForwardButton());
            for (int slot : Arrays.asList(46, 47, 49, 51, 52, 53)) {
                setButton(slot, new Button().setName(" ").setMaterial(Material.GRAY_STAINED_GLASS_PANE));
            }
        }
    }
}
