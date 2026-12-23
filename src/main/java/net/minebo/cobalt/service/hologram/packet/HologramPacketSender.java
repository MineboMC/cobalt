package net.minebo.cobalt.service.hologram.packet;

import com.github.retrooper.packetevents.PacketEvents;
import net.minebo.cobalt.util.ClientOrigin;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityType;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import net.kyori.adventure.text.Component;
import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.hologram.Hologram;
import net.minebo.cobalt.service.hologram.HologramLine;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class HologramPacketSender {

    // where an armor stand's name used to sit, so holograms made before text displays don't move
    private static final double NAME_HEIGHT = 2.3D;
    private static final int MAX_LINES = Hologram.MAX_LINES;
    private static final int FULL_BRIGHT = 15 << 4 | 15 << 20;
    private static final int NO_WRAP = 1000;
    private static final int NAMETAG_BACKGROUND = 0x40000000;
    private static final double ICON_SIZE = 0.5D;
    private static final double ICON_GAP = 0.1D;
    // keeps a flat hologram just off the floor so it doesn't flicker into it
    private static final double FLAT_LIFT = 0.05D;

    public void spawn(Player viewer, Hologram hologram, List<String> lines) {
        despawn(viewer, hologram);
        org.bukkit.Location base = hologram.location();
        if (base == null) return;
        List<HologramLine> parsed = parse(viewer, lines);
        double[] heights = layout(hologram, parsed);
        for (int i = 0; i < parsed.size(); i++) {
            spawnLine(viewer, hologram, i, parsed.get(i), heights[i]);
        }
    }

    public void update(Player viewer, Hologram hologram, List<String> previous, List<String> next) {
        List<HologramLine> before = parse(viewer, previous);
        List<HologramLine> after = parse(viewer, next);
        // only text changing in place keeps every line where it is, anything else moves the stack
        boolean textOnly = before.size() == after.size();
        for (int i = 0; textOnly && i < after.size(); i++) {
            if (!before.get(i).equals(after.get(i)) && !(before.get(i).isText() && after.get(i).isText())) textOnly = false;
        }
        if (!textOnly) {
            spawn(viewer, hologram, next);
            return;
        }
        for (int i = 0; i < after.size(); i++) {
            if (!before.get(i).equals(after.get(i))) {
                send(viewer, new WrapperPlayServerEntityMetadata(hologram.entityId(i), textData(after.get(i).text())));
                if (hologram.showsBack()) send(viewer, new WrapperPlayServerEntityMetadata(hologram.backEntityId(i), textData(after.get(i).text())));
            }
        }
    }

    public void teleport(Player viewer, Hologram hologram, List<String> lines) {
        org.bukkit.Location base = hologram.location();
        if (base == null) return;
        double[] heights = layout(hologram, parse(viewer, lines));
        for (int i = 0; i < heights.length; i++) {
            Vector3d position = position(hologram, base, heights[i]);
            send(viewer, new WrapperPlayServerEntityTeleport(hologram.entityId(i), new Location(position, hologram.yaw(), hologram.pitch()), false));
            if (hologram.showsBack()) {
                send(viewer, new WrapperPlayServerEntityTeleport(hologram.backEntityId(i), new Location(position, hologram.yaw() + 180F, -hologram.pitch()), false));
            }
        }
    }

    public void despawn(Player viewer, Hologram hologram, int lineCount) {
        despawn(viewer, hologram);
    }

    public void despawn(Player viewer, Hologram hologram) {
        int[] ids = new int[MAX_LINES * 2];
        for (int i = 0; i < MAX_LINES; i++) {
            ids[i] = hologram.entityId(i);
            ids[MAX_LINES + i] = hologram.backEntityId(i);
        }
        send(viewer, new WrapperPlayServerDestroyEntities(ids));
    }

    private void spawnLine(Player viewer, Hologram hologram, int index, HologramLine line, double height) {
        spawnLine(viewer, hologram, hologram.entityId(index), hologram.lineUuid(index), hologram.yaw(), hologram.pitch(), line, height);
        // items and blocks already look right from behind, text doesn't show at all
        if (hologram.showsBack() && line.isText()) {
            spawnLine(viewer, hologram, hologram.backEntityId(index), hologram.backUuid(index), hologram.yaw() + 180F, -hologram.pitch(), line, height);
        }
    }

    private void spawnLine(Player viewer, Hologram hologram, int entityId, UUID uuid, float yaw, float pitch, HologramLine line, double height) {
        org.bukkit.Location base = hologram.location();
        EntityType type = switch (line.type()) {
            case TEXT -> EntityTypes.TEXT_DISPLAY;
            case ITEM -> EntityTypes.ITEM_DISPLAY;
            case BLOCK -> EntityTypes.BLOCK_DISPLAY;
        };
        send(viewer, new WrapperPlayServerSpawnEntity(
                entityId,
                Optional.of(uuid),
                type,
                position(hologram, base, height),
                pitch, yaw, 0.0F, 0, Optional.empty()
        ));

        List<EntityData<?>> data = new ArrayList<>();
        data.add(new EntityData<>(15, EntityDataTypes.BYTE, (byte) hologram.billboard().ordinal()));
        data.add(new EntityData<>(16, EntityDataTypes.INT, FULL_BRIGHT));
        float scale = hologram.scale();
        switch (line.type()) {
            case TEXT -> {
                data.add(new EntityData<>(12, EntityDataTypes.VECTOR3F, new Vector3f(scale, scale, scale)));
                data.add(new EntityData<>(24, EntityDataTypes.INT, NO_WRAP));
                data.addAll(textData(line.text()));
            }
            case ITEM -> {
                float size = (float) ICON_SIZE * scale;
                data.add(new EntityData<>(12, EntityDataTypes.VECTOR3F, new Vector3f(size, size, size)));
                data.add(new EntityData<>(23, EntityDataTypes.ITEMSTACK, SpigotConversionUtil.fromBukkitItemStack(new ItemStack(line.material()))));
            }
            case BLOCK -> {
                // a block grows out from its corner, so shift it back to sit centered on the line
                float size = (float) ICON_SIZE * scale;
                data.add(new EntityData<>(11, EntityDataTypes.VECTOR3F, new Vector3f(-size / 2, -size / 2, -size / 2)));
                data.add(new EntityData<>(12, EntityDataTypes.VECTOR3F, new Vector3f(size, size, size)));
                data.add(new EntityData<>(23, EntityDataTypes.BLOCK_STATE,
                        SpigotConversionUtil.fromBukkitBlockData(line.material().createBlockData()).getGlobalId()));
            }
        }
        send(viewer, new WrapperPlayServerEntityMetadata(entityId, data));
    }

    /** An empty line drops its background too, otherwise it'd show as a small dark box. */
    private static List<EntityData<?>> textData(String text) {
        boolean empty = text == null || text.isEmpty();
        // Legacy (&) codes and MiniMessage tags both work here.
        return List.of(
                new EntityData<>(23, EntityDataTypes.ADV_COMPONENT, empty ? Component.empty() : Coloring.toComponent(text)),
                new EntityData<>(25, EntityDataTypes.INT, empty ? 0 : NAMETAG_BACKGROUND)
        );
    }

    private List<HologramLine> parse(Player viewer, List<String> lines) {
        return lines.stream().limit(MAX_LINES).map(line -> HologramLine.parse(translateLine(viewer, line))).toList();
    }

    /**
     * How far above the hologram's position each line's entity goes, stacked up from the bottom line.
     * Text sits on its slot's floor, items and blocks are centered in theirs.
     */
    private static double[] layout(Hologram hologram, List<HologramLine> lines) {
        double[] heights = new double[lines.size()];
        double floor = NAME_HEIGHT;
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (lines.get(i).isText()) {
                heights[i] = floor;
                floor += hologram.lineSpacing() * hologram.scale();
            } else {
                double size = ICON_SIZE * hologram.scale();
                heights[i] = floor + size / 2;
                floor += size + ICON_GAP * hologram.scale();
            }
        }
        return heights;
    }

    /**
     * Lines stack along the hologram's own up, so a tilted one keeps its lines apart instead of
     * piling them on top of each other. A flat one also drops the old name height and lies where it was put.
     */
    private static Vector3d position(Hologram hologram, org.bukkit.Location base, double height) {
        double yaw = Math.toRadians(hologram.yaw());
        double pitch = Math.toRadians(hologram.pitch());
        double lift = Math.max(NAME_HEIGHT * Math.cos(pitch), FLAT_LIFT);
        double along = height - NAME_HEIGHT;
        return new Vector3d(
                base.getX() - Math.sin(yaw) * Math.sin(pitch) * along,
                base.getY() + lift + Math.cos(pitch) * along,
                base.getZ() + Math.cos(yaw) * Math.sin(pitch) * along
        );
    }

    private void send(Player player, PacketWrapper<?> packet) {
        try {
            PacketEvents.getAPI().getPlayerManager().sendPacketSilently(player, ClientOrigin.shift(player, packet));
        } catch (Exception exception) {
            Cobalt.getInstance().getLogger().warning("[Hologram] Failed packet to " + player.getName() + ": " + exception.getMessage());
        }
    }

    public String translateLine(Player viewer, String string) {
        if (string == null) return "";
        return string.replace("%player%", viewer.getName());
    }
}
