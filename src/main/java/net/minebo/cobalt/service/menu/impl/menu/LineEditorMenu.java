package net.minebo.cobalt.service.menu.impl.menu;

import net.minebo.cobalt.CobaltAPI;
import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import net.minebo.cobalt.util.Coloring;
import net.minebo.cobalt.util.Formatting;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Edits an ordered list of lines, one button each: left-click rewrites a line in chat, right-click
 * removes it, shift-left/right moves it. An add button follows the last line and the bottom row holds
 * {@link #getControls}. Every change goes straight to {@link #save}, there's no separate save step.
 * The menu grows a row at a time with the lines, up to five rows of them.
 */
public abstract class LineEditorMenu extends Menu {

    public static final int MAX_LINES = 44; // five rows, less the add button

    private final Menu back;

    protected LineEditorMenu(String title, Menu back) {
        this.back = back;
        setTitle(title);
        setUpdateAfterClick(true);
    }

    /** The lines as they are now. Called on every redraw, so edits made elsewhere show up. */
    protected abstract List<String> currentLines();

    /** Stores {@code lines}, then runs {@code then} on the main thread to reopen the menu. */
    protected abstract void save(Player player, List<String> lines, Runnable then);

    /** Fewer lines than this can't be removed, and Clear All isn't offered. */
    protected int getMinLines() {
        return 0;
    }

    /** Extra lore under a line's preview, like what its click does. */
    protected List<String> describe(String line) {
        return List.of();
    }

    /** Sent after the chat prompt, for things like formatting help. */
    protected void sendHelp(Player player) {}

    /**
     * The bottom row, by column. Back sits in the middle and Clear All to its right; override to
     * add to or replace them.
     */
    protected Map<Integer, Button> getControls(Player player) {
        Map<Integer, Button> controls = new HashMap<>();
        controls.put(4, new Button()
                .setName(Formatting.smallText("<red>Back"))
                .setLines("<yellow>➥ Click <gray>to go back")
                .setMaterial(Material.RED_DYE)
                .onClick(clicker -> {
                    Button.playNeutral(clicker);
                    if (back == null) clicker.closeInventory();
                    else back.openMenu(clicker);
                }));
        if (getMinLines() == 0) controls.put(5, clearButton());
        return controls;
    }

    @Override
    public void rebuild(Player player) {
        clearButtons();
        List<String> lines = currentLines();
        int rows = Math.min(5, lines.size() / 9 + 1);
        setSize((rows + 1) * 9);

        int shown = Math.min(lines.size(), rows * 9 - 1);
        for (int i = 0; i < shown; i++) setButton(i, lineButton(lines, i));
        if (lines.size() < MAX_LINES) setButton(shown, addButton());

        int bottom = rows * 9;
        getControls(player).forEach((column, button) -> setButton(bottom + column, button));
        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, true);
    }

    private Button lineButton(List<String> lines, int index) {
        String line = lines.get(index);
        List<String> lore = new ArrayList<>();
        lore.add(line.isBlank() ? "<dark_gray><italic>Blank" : "<white>" + line);
        lore.addAll(describe(line));
        lore.add("");
        lore.add("<yellow>➥ Left-Click <gray>to edit");
        if (lines.size() > 1) lore.add("<gold>➥ Shift-Left/Right <gray>to move");
        if (lines.size() > getMinLines()) lore.add("<red>➥ Right-Click <gray>to remove");

        return new Button()
                .setName(Formatting.smallText("<#FDE047>Line " + (index + 1)))
                .setLines(() -> lore)
                .setMaterial(Material.PAPER)
                .setAmount(Math.min(64, index + 1))
                .addClickAction(ClickType.LEFT, player -> prompt(player, index, line))
                .addClickAction(ClickType.RIGHT, player -> change(player, current -> {
                    if (current.size() <= getMinLines() || index >= current.size()) return false;
                    current.remove(index);
                    return true;
                }))
                .addClickAction(ClickType.SHIFT_LEFT, player -> change(player, current -> swap(current, index, index - 1)))
                .addClickAction(ClickType.SHIFT_RIGHT, player -> change(player, current -> swap(current, index, index + 1)));
    }

    private Button addButton() {
        return new Button()
                .setName(Formatting.smallText("<#4ADE80>Add Line"))
                .setLines("<gray>Adds a line at the bottom.", "", "<green>➥ Click <gray>to add one")
                .setMaterial(Material.LIME_DYE)
                .onClick(player -> prompt(player, -1, null));
    }

    private Button clearButton() {
        return new Button()
                .setName(Formatting.smallText("<#F87171>Clear All"))
                .setLines("<gray>Removes every line.", "", "<red>➥ Click <gray>to clear them")
                .setMaterial(Material.BARRIER)
                .onClick(player -> {
                    if (currentLines().isEmpty()) {
                        Button.playFail(player);
                        return;
                    }
                    Button.playNeutral(player);
                    new ConfirmMenu("Clear every line?", confirmed -> {
                        if (confirmed) save(player, new ArrayList<>(), () -> done(player));
                        else openMenu(player);
                    }).openMenu(player);
                });
    }

    /** Index -1 adds a line at the end. */
    private void prompt(Player player, int index, String current) {
        player.closeInventory();
        Button.playNeutral(player);
        String question = index < 0 ? "<green>Type the new line." : "<green>Type the new text for line " + (index + 1) + ".";
        CobaltAPI.getPromptService().ask(player, question + " <gray>Type <red>cancel <gray>to go back.", 60,
                input -> change(player, lines -> {
                    if (index < 0) lines.add(input);
                    else if (index < lines.size()) lines.set(index, input);
                    else return false;
                    return true;
                }),
                () -> openMenu(player));
        if (current != null && !current.isBlank()) {
            player.sendMessage(Coloring.toComponent("<gray>Now: ")
                    .append(net.kyori.adventure.text.Component.text(current)
                            .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(Coloring.toComponent("<yellow>➥ Click <gray>to put it in your chat box")))
                            .clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand(current))));
        }
        sendHelp(player);
    }

    private interface Change {
        boolean apply(List<String> lines);
    }

    /** Applies {@code change} to fresh lines and saves, or plays the fail sound when it returns false. */
    private void change(Player player, Change change) {
        List<String> lines = new ArrayList<>(currentLines());
        if (!change.apply(lines)) {
            Button.playFail(player);
            openMenu(player);
            return;
        }
        save(player, lines, () -> done(player));
    }

    private void done(Player player) {
        if (!player.isOnline()) return;
        Button.playSuccess(player);
        openMenu(player);
    }

    private static boolean swap(List<String> lines, int from, int to) {
        if (from >= lines.size() || to < 0 || to >= lines.size()) return false;
        lines.set(from, lines.set(to, lines.get(from)));
        return true;
    }
}
