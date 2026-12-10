package net.minebo.cobalt.service.menu.impl.menu;

import lombok.Getter;
import net.minebo.cobalt.service.menu.construct.MenuHolder;
import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.*;
import java.util.function.Function;

public abstract class PaginatedMenu extends Menu {

    @Getter
    private final Player player;
    private final int displaySize;
    private final boolean autoUpdateOnOpen;

    @Getter
    private int currentPage = 0;
    @Getter
    private int maxPages = 0;
    /** How many page buttons there are in all, across every page. */
    private int totalButtons = 0;
    /** The size this build uses: displaySize, or less when {@link #isAutoSize()}. */
    private int currentSize;

    public PaginatedMenu(int displaySize, Player player) {
        this(displaySize, player, true);
    }

    protected PaginatedMenu(int displaySize, Player player, boolean autoUpdate) {
        this.displaySize = displaySize;
        this.player = player;
        this.autoUpdateOnOpen = autoUpdate;
        this.currentSize = displaySize;
    }

    /**
     * Shrinks the menu to as many rows as its page buttons need, between 3 rows and displaySize.
     * A menu with more than one page stays at full height so it doesn't jump about while paging.
     */
    public boolean isAutoSize() {
        return false;
    }

    /**
     * Frames the menu with the placeholder material: page buttons go in the 7 inner columns, the
     * header sits in the top border row and the page arrows in the bottom one. Inner slots with
     * nothing in them stay empty rather than being filled.
     */
    public boolean isBordered() {
        return false;
    }

    private int columns() {
        return isBordered() ? 7 : 9;
    }

    public Map<Integer, Button> getPagesButtons(Player player) {
        return Map.of();
    }

    public abstract String getTitle(Player player);

    public final Map<Integer, Button> getButtonsInRange(Player player) {
        Map<Integer, Button> allButtons = getPagesButtons(player);
        int buttonsPerPage = getButtonsPerPage();
        if (!updatePageCount(allButtons.size(), buttonsPerPage)) return new HashMap<>();

        List<Map.Entry<Integer, Button>> buttonList = new ArrayList<>(allButtons.entrySet());
        buttonList.sort(Map.Entry.comparingByKey()); // stable page order
        return buttonsInRange(buttonList, getButtonPositions(), buttonsPerPage, Map.Entry::getValue);
    }

    /** Lets a custom rebuild place a page into its own slots and build only the visible buttons. */
    protected final <T> void setPageButtons(List<T> items, List<Integer> positions, Function<? super T, ? extends Button> button) {
        int buttonsPerPage = positions.size();
        if (updatePageCount(items.size(), buttonsPerPage)) {
            buttonsInRange(items, positions, buttonsPerPage, button).forEach(this::setButton);
        }
    }

    private boolean updatePageCount(int size, int buttonsPerPage) {
        totalButtons = size;
        maxPages = buttonsPerPage <= 0 ? 0 : Math.ceilDiv(size, buttonsPerPage);
        currentPage = Math.min(currentPage, Math.max(0, maxPages - 1));
        return maxPages > 0;
    }

    private <T> Map<Integer, Button> buttonsInRange(
            List<T> items, List<Integer> positions, int buttonsPerPage, Function<? super T, ? extends Button> button) {
        Map<Integer, Button> buttonsInRange = new HashMap<>();
        int startIndex = currentPage * buttonsPerPage;
        int visible = Math.min(Math.min(buttonsPerPage, positions.size()), items.size() - startIndex);
        for (int index = 0; index < visible; index++) {
            buttonsInRange.put(positions.get(index), button.apply(items.get(startIndex + index)));
        }
        return buttonsInRange;
    }

    public List<Integer> getButtonPositions() {
        List<Integer> positions = new ArrayList<>();
        int start = getButtonsStartAt();
        int perPage = getButtonsPerPage();
        int columns = columns();
        int offset = isBordered() ? 1 : 0;

        for (int i = 0; i < perPage; i++) {
            int row = i / columns;
            int col = i % columns + offset;
            positions.add((row + (start / 9)) * 9 + col);
        }
        return positions;
    }

    public final Button getPreviousPageButton() {
        boolean canGoBack = currentPage > 0;
        if (canGoBack) {
            return new Button()
                    .setName("<green>⬅")
                    .setLines(
                            "<gray>Click to go to previous page",
                            "",
                            "<yellow>(" + (currentPage + 1) + "/" + Math.max(1, maxPages) + ")"
                    )
                    .setMaterial(Material.LIGHT_BLUE_CARPET)
                    .addClickAction(ClickType.LEFT, p -> {
                        if (currentPage > 0) {
                            currentPage--;
                            openMenu(p);
                        }
                    });
        } else {
            return new Button()
                    .setName("<gray>First Page")
                    .setLines("<red>You are on the first page")
                    .setMaterial(Material.GRAY_CARPET)
                    .addClickAction(ClickType.LEFT, p -> {});
        }
    }

    public final Button getNextPageButton() {
        boolean canGoForward = currentPage < maxPages - 1;
        if (canGoForward) {
            return new Button()
                    .setName("<green>➔")
                    .setLines(
                            "<gray>Click to go to next page",
                            "",
                            "<yellow>(" + (currentPage + 2) + "/" + Math.max(1, maxPages) + ")"
                    )
                    .setMaterial(Material.LIGHT_BLUE_CARPET)
                    .addClickAction(ClickType.LEFT, p -> {
                        if (currentPage < maxPages - 1) {
                            currentPage++;
                            openMenu(p);
                        }
                    });
        } else {
            return new Button()
                    .setName("<gray>Last Page")
                    .setLines("<red>You are on the last page")
                    .setMaterial(Material.GRAY_CARPET)
                    .addClickAction(ClickType.LEFT, p -> {});
        }
    }

    public Pair<Integer, Integer> getPageButtonPositions() {
        int lastRow = (currentSize / 9) - 1;
        // A border keeps its corners, so the arrows sit either side of the page info instead.
        return isBordered() ? new Pair<>(lastRow * 9 + 3, lastRow * 9 + 5) : new Pair<>(lastRow * 9, lastRow * 9 + 8);
    }

    public int getButtonsStartAt() {
        return 9;
    }

    public int getButtonsPerPage() {
        return (displaySize / 9 - 2) * columns(); // header + footer rows
    }

    public Map<Integer, Button> getHeaderItems(Player player) {
        return new HashMap<>();
    }

    public Material getPlaceholderMaterial() {
        return Material.GRAY_STAINED_GLASS_PANE;
    }

    public boolean hidePlaceholderName() {
        return true;
    }

    @Override
    public void rebuild(Player player) {
        clearButtons();

        // Header
        getHeaderItems(player).forEach(this::setButton);

        // Dynamic page content (recomputed each tick)
        getButtonsInRange(player).forEach(this::setButton);

        currentSize = displaySize;
        if (isAutoSize()) {
            int shown = maxPages > 1 ? getButtonsPerPage() : totalButtons;
            int contentRows = Math.clamp(Math.ceilDiv(shown, columns()), 1, Math.max(1, displaySize / 9 - 2));
            currentSize = (contentRows + 2) * 9;
        }
        setSize(currentSize);

        // Navigation + page info, only when there's somewhere to go
        if (maxPages > 1) {
            Pair<Integer, Integer> pos = getPageButtonPositions();
            if (currentPage > 0) setButton(pos.getFirst(), getPreviousPageButton());
            if (currentPage < maxPages - 1) setButton(pos.getSecond(), getNextPageButton());
            setButton(currentSize - 5, createPageInfoButton());
        }

        if (isBordered()) {
            Button border = new Button().setMaterial(getPlaceholderMaterial());
            if (hidePlaceholderName()) border.setName("");
            int bottom = currentSize - 9;
            for (int slot = 0; slot < currentSize; slot++) {
                int col = slot % 9;
                if (slot < 9 || slot >= bottom || col == 0 || col == 8) buttons.putIfAbsent(slot, border);
            }
        } else {
            fillEmpty(getPlaceholderMaterial(), hidePlaceholderName());
        }

        // A click repaints the open inventory in place, which can't change its height. If the
        // buttons now need a different number of rows, open it again at the new size.
        if (isAutoSize()) {
            MenuHolder holder = MenuHolder.of(player.getOpenInventory().getTopInventory());
            if (holder != null && holder.getMenu() == this && holder.getInventory().getSize() != currentSize) {
                openMenuLater(player);
            }
        }
    }

    @Override
    public final void openMenu(Player player) {
        setTitle(getTitle(player));
        setSize(displaySize);
        setAutoUpdate(autoUpdateOnOpen);
        setUpdateAfterClick(true);
        super.openMenu(player);
    }

    private Button createPageInfoButton() {
        int shownMax = Math.max(1, maxPages);
        int shownPage = Math.min(currentPage + 1, shownMax);

        return new Button()
                .setName("<gold>Page " + shownPage + "/" + shownMax)
                .setLines(
                        "",
                        "<gray>You are viewing page <yellow>" + shownPage,
                        "<gray>out of <yellow>" + shownMax + "<gray> total pages"
                )
                .setMaterial(Material.PAPER)
                .setAmount(Math.min(64, shownPage));
    }

    public void setCurrentPage(int page) {
        int maxIndex = Math.max(0, maxPages - 1);
        this.currentPage = Math.max(0, Math.min(page, maxIndex));
    }

    public static class Pair<F, S> {
        private final F first;
        private final S second;

        public Pair(F first, S second) {
            this.first = first;
            this.second = second;
        }

        public F getFirst() {
            return first;
        }

        public S getSecond() {
            return second;
        }
    }
}
