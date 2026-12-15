package net.minebo.cobalt.service.hologram.menu;

import net.minebo.cobalt.service.hologram.Hologram;
import net.minebo.cobalt.service.hologram.HologramService;
import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.service.menu.construct.Menu;
import net.minebo.cobalt.service.menu.impl.menu.ConfirmMenu;
import org.bukkit.Material;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public final class HologramEditorMenu extends Menu {

    private static final float SCALE_STEP = 0.25F;

    private final HologramService service;
    private final Hologram hologram;

    public HologramEditorMenu(HologramService service, Hologram hologram) {
        this.service = service;
        this.hologram = hologram;
        setTitle(hologram == null ? "<yellow>Holograms" : "<yellow>" + hologram.id());
        setSize(27);
        setUpdateAfterClick(true);
        build();
    }

    private void build() {
        clearButtons();
        if (hologram == null) {
            int slot = 0;
            for (Hologram listed : service.registry().all()) {
                if (listed.internal()) continue;
                if (slot >= 26) break;
                Hologram target = listed;
                setButton(slot++, new Button()
                        .setName("<yellow>" + listed.id())
                        .setLines("<gray>" + listed.lines().size() + " lines")
                        .setMaterial(Material.ARMOR_STAND)
                        .addClickAction(ClickType.LEFT, player -> new HologramEditorMenu(service, target).openMenu(player)));
            }
            fillEmpty(Material.GRAY_STAINED_GLASS_PANE, true);
            return;
        }

        setButton(10, new Button()
                .setName("<gold>Lay flat")
                .setLines(
                        hologram.isFlat() ? "<green>On: faces up, reads from above" : "<white>Off: stands upright",
                        "<gray>Click to toggle")
                .setMaterial(Material.OAK_PRESSURE_PLATE)
                .addClickAction(ClickType.LEFT, player -> service.setFlat(hologram, player, !hologram.isFlat())));

        setButton(11, new Button()
                .setName("<aqua>Move here")
                .setMaterial(Material.ENDER_PEARL)
                .addClickAction(ClickType.LEFT, player -> service.teleportHere(hologram, player)));

        setButton(12, new Button()
                .setName("<gold>Lines")
                .setLines("<white>" + hologram.lines().size() + " line(s)", "<gray>/holo line add " + hologram.id() + " &aText")
                .setMaterial(Material.PAPER)
                .addClickAction(ClickType.LEFT, player -> new HologramLinesMenu(service, hologram).openMenu(player)));

        Billboard[] billboards = Billboard.values();
        setButton(13, new Button()
                .setName("<light_purple>Billboard")
                .setLines(
                        "<white>" + describe(hologram.billboard()),
                        "",
                        "<gray>Left click to change",
                        "<gray>Right click to face you")
                .setMaterial(Material.ITEM_FRAME)
                .addClickAction(ClickType.LEFT, player -> {
                    boolean wasCenter = hologram.billboard() == Billboard.CENTER;
                    service.setBillboard(hologram, billboards[(hologram.billboard().ordinal() + 1) % billboards.length]);
                    if (wasCenter) service.face(hologram, player);
                })
                .addClickAction(ClickType.RIGHT, player -> service.face(hologram, player)));

        setButton(14, new Button()
                .setName("<green>Scale")
                .setLines(
                        "<white>" + hologram.scale() + "x",
                        "",
                        "<gray>Left click to grow",
                        "<gray>Right click to shrink")
                .setMaterial(Material.SLIME_BALL)
                .addClickAction(ClickType.LEFT, player -> service.setScale(hologram, hologram.scale() + SCALE_STEP))
                .addClickAction(ClickType.RIGHT, player -> service.setScale(hologram, hologram.scale() - SCALE_STEP)));

        setButton(15, new Button()
                .setName("<aqua>View distance")
                .setLines("<white>" + hologram.viewDistance() + " blocks")
                .setMaterial(Material.SPYGLASS));

        setButton(16, new Button()
                .setName("<yellow>Both sides")
                .setLines(
                        hologram.doubleSided() ? "<green>On: readable from behind" : "<white>Off: front only",
                        hologram.billboard() == Billboard.FIXED ? "" : "<gray>Only shows with a fixed billboard",
                        "<gray>Click to toggle")
                .setMaterial(Material.GLASS_PANE)
                .addClickAction(ClickType.LEFT, player -> service.setDoubleSided(hologram, !hologram.doubleSided())));

        setButton(22, new Button()
                .setName("<red>Delete")
                .setMaterial(Material.TNT)
                .addClickAction(ClickType.LEFT, player -> new ConfirmMenu("Delete " + hologram.id(), confirmed -> {
                    if (confirmed) service.delete(hologram);
                    else new HologramEditorMenu(service, hologram).openMenu(player);
                }).openMenu(player)));

        fillEmpty(Material.GRAY_STAINED_GLASS_PANE, true);
    }

    @Override
    public void rebuild(Player player) {
        build();
    }

    private static String describe(Billboard billboard) {
        return switch (billboard) {
            case CENTER -> "Center: always faces you";
            case FIXED -> "Fixed: never turns";
            case VERTICAL -> "Vertical: turns side to side";
            case HORIZONTAL -> "Horizontal: tilts up and down";
        };
    }
}