package net.minebo.cobalt.service.menu.impl.menu;

import lombok.Getter;
import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.List;
import java.util.function.Function;

/**
 * Shows a grid of items that scrolls a row (or column) at a time instead of flipping pages.
 * Call {@link #setScrollContent} from rebuild, then place {@link #getScrollBackButton} and
 * {@link #getScrollForwardButton} where you want them.
 */
public class ScrollingMenu extends Menu {

    public enum Direction { VERTICAL, HORIZONTAL }

    private final Direction direction;
    @Getter
    private int offset = 0;
    @Getter
    private int maxOffset = 0;
    private int visibleLines = 1;

    public ScrollingMenu() {
        this(Direction.VERTICAL);
    }

    public ScrollingMenu(Direction direction) {
        this.direction = direction;
    }

    /**
     * Lays the items out in a grid starting at {@code firstSlot}, {@code columns} wide and
     * {@code rows} tall, showing the part that is scrolled to.
     */
    protected final <T> void setScrollContent(List<T> items, int firstSlot, int columns, int rows, Function<? super T, ? extends Button> button) {
        boolean vertical = direction == Direction.VERTICAL;
        int lineLength = vertical ? columns : rows;
        visibleLines = vertical ? rows : columns;
        maxOffset = Math.max(0, Math.ceilDiv(items.size(), lineLength) - visibleLines);
        offset = Math.min(offset, maxOffset);

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int index = vertical
                        ? (row + offset) * columns + column
                        : (column + offset) * rows + row;
                if (index < items.size()) {
                    setButton(firstSlot + row * 9 + column, button.apply(items.get(index)));
                }
            }
        }
    }

    /** Scrolls by {@code lines} rows (or columns), negative goes back. */
    public void scroll(Player player, int lines) {
        offset = Math.clamp(maxOffset, 0, offset + lines);
        refresh(player);
    }

    /** Up, or left for horizontal menus. Shift-click jumps a whole view. */
    public Button getScrollBackButton() {
        return scrollButton(-1, offset > 0, direction == Direction.VERTICAL ? "<green>⬆ Scroll Up" : "<green>⬅ Scroll Left");
    }

    /** Down, or right for horizontal menus. Shift-click jumps a whole view. */
    public Button getScrollForwardButton() {
        return scrollButton(1, offset < maxOffset, direction == Direction.VERTICAL ? "<green>⬇ Scroll Down" : "<green>➡ Scroll Right");
    }

    private Button scrollButton(int step, boolean canScroll, String name) {
        if (!canScroll) {
            return new Button()
                    .setName("<gray>" + Coloring.strip(name))
                    .setLines("<red>Nothing more this way")
                    .setMaterial(Material.GRAY_DYE);
        }

        return new Button()
                .setName(name)
                .setLines("<gray>Click to scroll", "<gray>Shift-click to jump a page")
                .setMaterial(Material.ARROW)
                .addClickAction(ClickType.LEFT, player -> scroll(player, step))
                .addClickAction(ClickType.RIGHT, player -> scroll(player, step))
                .addClickAction(ClickType.SHIFT_LEFT, player -> scroll(player, step * visibleLines))
                .addClickAction(ClickType.SHIFT_RIGHT, player -> scroll(player, step * visibleLines));
    }
}
