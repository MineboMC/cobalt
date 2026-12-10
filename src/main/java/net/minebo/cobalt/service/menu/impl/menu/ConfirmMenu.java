package net.minebo.cobalt.service.menu.impl.menu;

import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Cancel on the left, the subject in the middle, confirm on the right. Titled plainly "CONFIRM". */
public class ConfirmMenu extends Menu {

    public ConfirmMenu(String question, Consumer<Boolean> callback) {
        this(question, null, List.of(), player -> callback.accept(true), player -> callback.accept(false));
    }

    /**
     * @param question what's being confirmed, shown on the confirm button (can be null)
     * @param subject  shown between the two choices (can be null)
     * @param details  extra lines on the confirm button, like a price or a warning
     */
    public ConfirmMenu(String question, Button subject, List<String> details, Consumer<Player> onConfirm, Consumer<Player> onCancel) {
        setTitle("CONFIRM");
        setSize(27);

        List<String> confirmLines = new ArrayList<>();
        if (question != null && !question.isBlank()) confirmLines.add("<gray>" + question);
        confirmLines.addAll(details);

        setButton(11, choice(Material.RED_STAINED_GLASS_PANE, "<red><bold>Cancel", List.of(), onCancel));
        if (subject != null) setButton(13, subject);
        setButton(15, choice(Material.LIME_STAINED_GLASS_PANE, "<green><bold>Confirm", confirmLines, onConfirm));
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
