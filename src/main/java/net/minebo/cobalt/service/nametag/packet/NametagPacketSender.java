package net.minebo.cobalt.service.nametag.packet;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.nametag.Nametag;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NametagPacketSender {

    private static final String BELOW_NAME = "cobalt_below";
    private static final int BELOW_NAME_SLOT = 2;
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    /** Viewers whose client has the below-name objective, and of those, the ones it's showing for. */
    private final Set<UUID> belowNameCreated = ConcurrentHashMap.newKeySet();
    private final Set<UUID> belowNameShown = ConcurrentHashMap.newKeySet();

    public void create(Player viewer, Player target, Nametag nametag) {
        send(viewer, new WrapperPlayServerTeams(
                teamName(target.getUniqueId()),
                WrapperPlayServerTeams.TeamMode.CREATE,
                info(nametag, teamPrefix(viewer, target, nametag), collisionRule(target)),
                List.of(HiddenNames.entry(viewer, target.getUniqueId(), target.getName()))
        ));
        if (!nametag.belowName().isEmpty()) setBelowName(viewer, target, nametag.belowName());
    }

    public void update(Player viewer, Player target, Nametag previous, Nametag next) {
        send(viewer, new WrapperPlayServerTeams(
                teamName(target.getUniqueId()),
                WrapperPlayServerTeams.TeamMode.UPDATE,
                info(next, teamPrefix(viewer, target, next), collisionRule(target)),
                List.of()
        ));

        if (next.belowName().equals(previous.belowName())) return;
        if (next.belowName().isEmpty()) {
            send(viewer, new WrapperPlayServerResetScore(HiddenNames.entry(viewer, target.getUniqueId(), target.getName()), BELOW_NAME));
        } else {
            setBelowName(viewer, target, next.belowName());
        }
    }

    public void remove(Player viewer, UUID targetId, String targetName) {
        send(viewer, new WrapperPlayServerTeams(
                teamName(targetId),
                WrapperPlayServerTeams.TeamMode.REMOVE,
                Optional.empty(),
                List.of()
        ));
        if (belowNameCreated.contains(viewer.getUniqueId()) && targetName != null) {
            send(viewer, new WrapperPlayServerResetScore(HiddenNames.entry(viewer, targetId, targetName), BELOW_NAME));
        }
    }

    /**
     * The below-name line is on for everyone once it's shown, a name without a score of its own gets an empty
     * one, so it's only shown while someone the viewer can see has a line.
     */
    public void showBelowName(Player viewer, boolean show) {
        if (show == belowNameShown.contains(viewer.getUniqueId())) return;

        if (show) {
            createBelowName(viewer);
            send(viewer, new WrapperPlayServerDisplayScoreboard(BELOW_NAME_SLOT, BELOW_NAME));
            belowNameShown.add(viewer.getUniqueId());
        } else {
            send(viewer, new WrapperPlayServerDisplayScoreboard(BELOW_NAME_SLOT, ""));
            belowNameShown.remove(viewer.getUniqueId());
        }
    }

    public void forgetViewer(UUID viewerId) {
        belowNameCreated.remove(viewerId);
        belowNameShown.remove(viewerId);
    }

    public static String teamName(UUID targetId) {
        String raw = targetId.toString().replace("-", "");
        return "nt" + raw.substring(0, 14);
    }

    /** The whole line is the score's fixed text, the objective's own title is empty. */
    private void setBelowName(Player viewer, Player target, String line) {
        createBelowName(viewer);
        send(viewer, new WrapperPlayServerUpdateScore(
                HiddenNames.entry(viewer, target.getUniqueId(), target.getName()),
                WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
                BELOW_NAME,
                0,
                null,
                ScoreFormat.fixedScore(parse(line))
        ));
    }

    private void createBelowName(Player viewer) {
        if (!belowNameCreated.add(viewer.getUniqueId())) return;

        send(viewer, new WrapperPlayServerScoreboardObjective(
                BELOW_NAME,
                WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE,
                Component.empty(),
                WrapperPlayServerScoreboardObjective.RenderType.INTEGER,
                ScoreFormat.blankScore()
        ));
    }

    /**
     * Everyone else's client has a blank stand-in name for the target, so their real name goes here in full color.
     * Your own name isn't swapped. Only Lunar draws it, and it reads the prefix as plain text, so the prefix is sent
     * as raw color codes ending on your name's color, which it carries on to your name.
     */
    private static Component teamPrefix(Player viewer, Player target, Nametag nametag) {
        if (!viewer.equals(target)) {
            return Component.empty()
                    .append(parse(nametag.prefix()))
                    .append(nametag.name() != null ? nametag.name() : Component.text(target.getName(), nametag.color()));
        }
        TextColor color = firstColor(nametag.name());
        return Component.text(LEGACY.serialize(parse(nametag.prefix())) + colorCodes(color != null ? color : nametag.color()));
    }

    /** §x§r§r§g§g§b§b, the legacy form of a hex color. */
    private static String colorCodes(TextColor color) {
        StringBuilder codes = new StringBuilder("§x");
        for (char digit : String.format("%06x", color.value()).toCharArray()) {
            codes.append('§').append(digit);
        }
        return codes.toString();
    }

    /** A gradient's made of one colored piece per letter, this finds the first. */
    private static TextColor firstColor(Component component) {
        if (component == null) return null;
        if (component.color() != null) return component.color();
        for (Component child : component.children()) {
            TextColor color = firstColor(child);
            if (color != null) return color;
        }
        return null;
    }

    /**
     * The server pushes players by its own teams, Paper's collideRule one when player collisions are off. The client
     * only has the nametag's team to go on, so it gets the same rule or it'd push you where the server won't.
     * A player made non-collidable can't be pushed at all, so their client stops pushing itself too.
     */
    private static WrapperPlayServerTeams.CollisionRule collisionRule(Player target) {
        if (!target.isCollidable()) return WrapperPlayServerTeams.CollisionRule.NEVER;
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getEntryTeam(target.getName());
        if (team == null) return WrapperPlayServerTeams.CollisionRule.ALWAYS;
        return switch (team.getOption(Team.Option.COLLISION_RULE)) {
            case NEVER -> WrapperPlayServerTeams.CollisionRule.NEVER;
            case FOR_OTHER_TEAMS -> WrapperPlayServerTeams.CollisionRule.PUSH_OTHER_TEAMS;
            case FOR_OWN_TEAM -> WrapperPlayServerTeams.CollisionRule.PUSH_OWN_TEAM;
            default -> WrapperPlayServerTeams.CollisionRule.ALWAYS;
        };
    }

    private static WrapperPlayServerTeams.ScoreBoardTeamInfo info(Nametag nametag, Component prefix, WrapperPlayServerTeams.CollisionRule collision) {
        WrapperPlayServerTeams.NameTagVisibility visibility = nametag.visible()
                ? WrapperPlayServerTeams.NameTagVisibility.ALWAYS
                : WrapperPlayServerTeams.NameTagVisibility.NEVER;
        return new WrapperPlayServerTeams.ScoreBoardTeamInfo(
                Component.empty(),
                prefix,
                parse(nametag.suffix()),
                visibility,
                collision,
                nametag.color(),
                WrapperPlayServerTeams.OptionData.NONE
        );
    }

    /**
     * Supports legacy (&) codes and MiniMessage tags in the same string.
     */
    private static Component parse(String text) {
        return Coloring.toComponent(text);
    }

    private void send(Player player, PacketWrapper<?> packet) {
        try {
            PacketEvents.getAPI().getPlayerManager().sendPacketSilently(player, packet);
        } catch (Exception exception) {
            Cobalt.getInstance().getLogger().warning("[Nametag] Failed to send packet to "
                    + player.getName() + ": " + exception.getMessage());
            exception.printStackTrace();
        }
    }
}
