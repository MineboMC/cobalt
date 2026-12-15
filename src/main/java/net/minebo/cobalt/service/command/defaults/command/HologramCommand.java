package net.minebo.cobalt.service.command.defaults.command;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandHelp;
import co.aikar.commands.annotation.CatchUnknown;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.HelpCommand;
import co.aikar.commands.annotation.Optional;
import co.aikar.commands.annotation.Subcommand;
import co.aikar.commands.annotation.Syntax;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minebo.cobalt.CobaltAPI;
import net.minebo.cobalt.service.hologram.Hologram;
import net.minebo.cobalt.service.hologram.HologramLine;
import net.minebo.cobalt.service.hologram.HologramService;
import net.minebo.cobalt.service.hologram.menu.HologramEditorMenu;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.Player;

import java.io.IOException;


@CommandAlias("holo|hologram|hd")
@CommandPermission("cobalt.hologram")
@Description("Create and manage packet holograms.")
public final class HologramCommand extends BaseCommand {

    @Default
    @CatchUnknown
    @HelpCommand
    @Description("Shows this help menu.")
    public void onHelp(CommandSender sender, CommandHelp help) {
        help.showHelp();
    }

    @Subcommand("reload")
    @Description("Reload holograms from storage.")
    public void onReload(CommandSender sender) {
        try {
            CobaltAPI.getHologramService().reload();
            sender.sendMessage(Component.text("Holograms reloaded.", NamedTextColor.GREEN));
        } catch (IOException exception) {
            sender.sendMessage(Component.text("Could not reload holograms. " + exception.getMessage(), NamedTextColor.RED));
        }
    }

    @Subcommand("create")
    @Syntax("[id]")
    @Description("Create a hologram at your location.")
    public void onCreate(Player player, @Optional String id) {
        String resolvedId = id == null || id.isBlank() ? player.getName() + "-Holo" : id;
        if (CobaltAPI.getHologramService().byId(resolvedId) != null) {
            player.sendMessage(Component.text("A hologram named " + resolvedId + " already exists.", NamedTextColor.RED));
            return;
        }
        Hologram hologram = CobaltAPI.getHologramService().create(player, resolvedId);
        player.sendMessage(Component.text("Created hologram " + hologram.id() + ". /holo manage " + hologram.id(), NamedTextColor.GREEN));
    }

    @Subcommand("list")
    @Description("List all holograms.")
    public void onList(Player player) {
        boolean any = false;
        for (Hologram hologram : CobaltAPI.getHologramService().registry().all()) {
            if (hologram.internal()) {
                continue;
            }
            any = true;
            player.sendMessage(Component.text("- " + hologram.id() + " (" + hologram.lines().size() + " lines)", NamedTextColor.YELLOW));
        }
        if (!any) {
            player.sendMessage(Component.text("No holograms.", NamedTextColor.GRAY));
        }
    }

    @Subcommand("manage|menu|edit")
    @Syntax("[id]")
    @Description("Open the hologram editor menu.")
    @CommandCompletion("@holograms")
    public void onManage(Player player, @Optional Hologram hologram) {
        new HologramEditorMenu(CobaltAPI.getHologramService(), hologram).openMenu(player);
    }

    @Subcommand("here|bring|s|movehere")
    @Syntax("<id>")
    @Description("Move a hologram to your location.")
    @CommandCompletion("@holograms")
    public void onHere(Player player, Hologram hologram) {
        CobaltAPI.getHologramService().teleportHere(hologram, player);
        player.sendMessage(Component.text("Moved " + hologram.id() + " to you.", NamedTextColor.GREEN));
    }

    @Subcommand("line add")
    @Syntax("<id> <text>")
    @Description("Add a line to a hologram.")
    @CommandCompletion("@holograms @nothing")
    public void onLineAdd(Player player, Hologram hologram, String text) {
        CobaltAPI.getHologramService().addLine(hologram, text);
        player.sendMessage(Component.text("Added line #" + (hologram.lines().size() - 1) + ".", NamedTextColor.GREEN));
    }

    @Subcommand("line item")
    @Syntax("<id> [material]")
    @Description("Add a floating item line, the one in your hand if no material is given.")
    @CommandCompletion("@holograms @nothing")
    public void onLineItem(Player player, Hologram hologram, @Optional String material) {
        addIconLine(player, hologram, "item", material);
    }

    @Subcommand("line block")
    @Syntax("<id> [material]")
    @Description("Add a floating block line, the one in your hand if no material is given.")
    @CommandCompletion("@holograms @nothing")
    public void onLineBlock(Player player, Hologram hologram, @Optional String material) {
        addIconLine(player, hologram, "block", material);
    }

    private void addIconLine(Player player, Hologram hologram, String type, String material) {
        String name = material == null ? player.getInventory().getItemInMainHand().getType().name() : material;
        String line = "#" + type + ": " + name;
        if (HologramLine.parse(line).isText()) {
            player.sendMessage(Component.text(name.toLowerCase() + " isn't a valid " + type + ".", NamedTextColor.RED));
            return;
        }
        CobaltAPI.getHologramService().addLine(hologram, line);
        player.sendMessage(Component.text("Added " + type + " line #" + (hologram.lines().size() - 1) + ".", NamedTextColor.GREEN));
    }

    @Subcommand("line set")
    @Syntax("<id> <index> <text>")
    @Description("Change a line on a hologram.")
    @CommandCompletion("@holograms @range:0-9 @nothing")
    public void onLineSet(Player player, Hologram hologram, int index, String text) {
        if (!CobaltAPI.getHologramService().setLine(hologram, index, text)) {
            player.sendMessage(Component.text("No line at " + index, NamedTextColor.RED));
            return;
        }
        player.sendMessage(Component.text("Updated line #" + index + ".", NamedTextColor.GREEN));
    }

    @Subcommand("line remove")
    @Syntax("<id> <index>")
    @Description("Remove a line from a hologram.")
    @CommandCompletion("@holograms @range:0-9")
    public void onLineRemove(Player player, Hologram hologram, int index) {
        if (!CobaltAPI.getHologramService().removeLine(hologram, index)) {
            player.sendMessage(Component.text("No line at " + index, NamedTextColor.RED));
            return;
        }
        player.sendMessage(Component.text("Removed line #" + index + ".", NamedTextColor.GREEN));
    }

    @Subcommand("viewdistance|range")
    @Syntax("<id> <blocks>")
    @Description("Set how far away players can see a hologram.")
    @CommandCompletion("@holograms 16|32|48|64")
    public void onViewDistance(Player player, Hologram hologram, double blocks) {
        CobaltAPI.getHologramService().setViewDistance(hologram, blocks);
        player.sendMessage(Component.text("View distance set to " + hologram.viewDistance(), NamedTextColor.GREEN));
    }

    @Subcommand("billboard")
    @Syntax("<id> <center|fixed|vertical|horizontal>")
    @Description("Set how a hologram turns to face players.")
    @CommandCompletion("@holograms center|fixed|vertical|horizontal")
    public void onBillboard(Player player, Hologram hologram, Billboard billboard) {
        HologramService service = CobaltAPI.getHologramService();
        boolean wasCenter = hologram.billboard() == Billboard.CENTER;
        service.setBillboard(hologram, billboard);
        // its rotation never showed while centered, so start it off facing whoever set it
        if (wasCenter && billboard != Billboard.CENTER) service.face(hologram, player);
        player.sendMessage(Component.text("Billboard set to " + billboard.name().toLowerCase() + ".", NamedTextColor.GREEN));
    }

    @Subcommand("doublesided|bothsides")
    @Syntax("<id> [true|false]")
    @Description("Make a fixed hologram readable from behind too.")
    @CommandCompletion("@holograms true|false")
    public void onDoubleSided(Player player, Hologram hologram, @Optional Boolean doubleSided) {
        boolean value = doubleSided == null ? !hologram.doubleSided() : doubleSided;
        CobaltAPI.getHologramService().setDoubleSided(hologram, value);
        player.sendMessage(Component.text(value ? "Readable from both sides." : "Readable from the front only.", NamedTextColor.GREEN));
        if (value && hologram.billboard() != Billboard.FIXED) {
            player.sendMessage(Component.text("It only shows once the billboard is fixed: /holo billboard " + hologram.id() + " fixed", NamedTextColor.GRAY));
        }
    }

    @Subcommand("scale")
    @Syntax("<id> <scale>")
    @Description("Make a hologram bigger or smaller.")
    @CommandCompletion("@holograms 0.5|1|1.5|2|3")
    public void onScale(Player player, Hologram hologram, float scale) {
        CobaltAPI.getHologramService().setScale(hologram, scale);
        player.sendMessage(Component.text("Scale set to " + hologram.scale() + "x.", NamedTextColor.GREEN));
    }

    @Subcommand("face")
    @Syntax("<id>")
    @Description("Turn a hologram to face you.")
    @CommandCompletion("@holograms")
    public void onFace(Player player, Hologram hologram) {
        CobaltAPI.getHologramService().face(hologram, player);
        player.sendMessage(Component.text("Turned " + hologram.id() + " to face you.", NamedTextColor.GREEN));
    }

    @Subcommand("rotate")
    @Syntax("<id> <yaw> [pitch]")
    @Description("Set which way a hologram faces.")
    @CommandCompletion("@holograms 0|90|180|-90 0|-90")
    public void onRotate(Player player, Hologram hologram, float yaw, @Default("0") float pitch) {
        CobaltAPI.getHologramService().setRotation(hologram, yaw, pitch);
        player.sendMessage(Component.text("Rotated " + hologram.id() + " to " + hologram.yaw() + ", " + hologram.pitch() + ".", NamedTextColor.GREEN));
    }

    @Subcommand("flat")
    @Syntax("<id> [true|false]")
    @Description("Lay a hologram flat, facing up, so it reads from above.")
    @CommandCompletion("@holograms true|false")
    public void onFlat(Player player, Hologram hologram, @Optional Boolean flat) {
        boolean value = flat == null ? !hologram.isFlat() : flat;
        CobaltAPI.getHologramService().setFlat(hologram, player, value);
        player.sendMessage(Component.text(value ? "Laid " + hologram.id() + " flat, facing up." : "Stood " + hologram.id() + " back up.", NamedTextColor.GREEN));
    }

    @Subcommand("straighten|straight")
    @Syntax("<id>")
    @Description("Make a hologram flat and square it up to the nearest direction.")
    @CommandCompletion("@holograms")
    public void onStraighten(Player player, Hologram hologram) {
        HologramService service = CobaltAPI.getHologramService();
        // a centered one turns to face everyone, so it's made flat first, starting off facing whoever straightened it
        if (hologram.billboard() == Billboard.CENTER) {
            service.setBillboard(hologram, Billboard.FIXED);
            service.face(hologram, player);
        }
        float yaw = Math.round(hologram.yaw() / 90F) * 90F;
        // a flat one stays flat, it just gets squared up
        service.setRotation(hologram, yaw, Math.round(hologram.pitch() / 90F) * 90F);
        String[] directions = {"south", "west", "north", "east"};
        String facing = directions[Math.floorMod(Math.round(yaw / 90F), 4)];
        player.sendMessage(Component.text("Straightened " + hologram.id() + ", it faces " + facing + ".", NamedTextColor.GREEN));
    }

    @Subcommand("delete")
    @Syntax("<id>")
    @Description("Delete a hologram.")
    @CommandCompletion("@holograms")
    public void onDelete(Player player, Hologram hologram) {
        CobaltAPI.getHologramService().delete(hologram);
        player.sendMessage(Component.text("Deleted " + hologram.id(), NamedTextColor.RED));
    }

}
