package net.minebo.cobalt.service.menu.impl.menu;

import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ConfirmMenu extends Menu {

    public ConfirmMenu(String title, Consumer<Boolean> callback) {
        this(title, null, List.of(), player -> callback.accept(true), player -> callback.accept(false));
    }

    /**
     * @param subject shown between the two choices, what's being confirmed (can be null)
     * @param details extra lines on the confirm button, like a price or a warning
     */
    public ConfirmMenu(String title, Button subject, List<String> details, Consumer<Player> onConfirm, Consumer<Player> onCancel) {
        setTitle("<green>Confirm: " + title);
        setSize(27);

        List<String> confirmLines = new ArrayList<>(details);
        if (!confirmLines.isEmpty()) confirmLines.add("");
        confirmLines.add("<gray>Click to confirm this action.");

        setButton(11, choice(Material.GREEN_WOOL, "<green><bold>Confirm", confirmLines, onConfirm));
        setButton(15, choice(Material.RED_WOOL, "<red><bold>Cancel", List.of("<gray>Click to cancel this action."), onCancel));
        if (subject != null) setButton(13, subject);

        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, true);
    }

    private static Button choice(Material material, String name, List<String> lines, Consumer<Player> action) {
        return new Button()
                .setMaterial(material)
                .setName(name)
                .setLines(() -> lines)
                .onClick(player -> {
                    player.closeInventory();
                    action.accept(player);
                });
    }
}
