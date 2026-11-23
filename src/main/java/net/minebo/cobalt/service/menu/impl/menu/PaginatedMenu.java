package net.minebo.cobalt.service.menu.impl.menu;

import lombok.Getter;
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

    public PaginatedMenu(int displaySize, Player player) {
        this(displaySize, player, true);
    }

    protected PaginatedMenu(int displaySize, Player player, boolean autoUpdate) {
        this.displaySize = displaySize;
        this.player = player;
        this.autoUpdateOnOpen = autoUpdate;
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

        for (int i = 0; i < perPage; i++) {
            int row = i / 9;
            int col = i % 9;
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
        int lastRow = (displaySize / 9) - 1;
        return new Pair<>(lastRow * 9, lastRow * 9 + 8);
    }

    public int getButtonsStartAt() {
        return 9;
    }

    public int getButtonsPerPage() {
        return displaySize - 18; // header + footer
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

        // Navigation + page info
        if (maxPages > 1) {
            Pair<Integer, Integer> pos = getPageButtonPositions();
            setButton(pos.getFirst(), getPreviousPageButton());
            setButton(pos.getSecond(), getNextPageButton());
            setButton(displaySize / 2, createPageInfoButton());
        }

        fillEmpty(getPlaceholderMaterial(), hidePlaceholderName());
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
