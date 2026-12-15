package net.minebo.cobalt.service.hologram;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;

@Getter
@Accessors(fluent = true)
public final class Hologram {

    public static final int MAX_LINES = 32;

    private final String id;
    private final int baseEntityId;
    @Getter(AccessLevel.PACKAGE)
    private final boolean loadedFromStore;
    private String worldName;
    private double x;
    private double y;
    private double z;
    private double lineSpacing = 0.28D;
    private double viewDistance = 32.0D;
    private boolean internal;
    private Billboard billboard = Billboard.CENTER;
    /** A fixed hologram only reads from the front, this adds a copy facing the other way. */
    private boolean doubleSided;
    private float scale = 1.0F;
    /** Which way it faces when the billboard doesn't turn it toward the viewer. */
    private float yaw;
    private float pitch;
    private final List<String> lines = new ArrayList<>();
    /**
     * Fills in each line for one viewer before it's sent, for things that differ per player. Runs
     * on every refresh (every 5 ticks) for every viewer in range, so keep it cheap. Not saved.
     */
    private BiFunction<Player, String, String> viewerLines;

    public Hologram(String id, int baseEntityId, Location location) {
        this(id, baseEntityId, location, false);
    }

    Hologram(String id, int baseEntityId, Location location, boolean loadedFromStore) {
        this.id = id;
        this.baseEntityId = baseEntityId;
        this.loadedFromStore = loadedFromStore;
        setLocation(location);
    }

    public int entityId(int line) { return baseEntityId + line; }

    public Location location() {
        World world = worldName == null ? null : Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world, x, y, z);
    }

    public void setLocation(Location location) {
        if (location == null || location.getWorld() == null) return;
        setPosition(location.getWorld().getName(), location.getX(), location.getY(), location.getZ());
    }

    /** Works even when the world isn't loaded yet; {@link #location()} resolves it once it is. */
    public void setPosition(String worldName, double x, double y, double z) {
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void setLines(List<String> lines) {
        this.lines.clear();
        if (lines != null) this.lines.addAll(lines);
    }

    public void addLine(String line) { lines.add(line == null ? "" : line); }

    public boolean setLine(int index, String line) {
        if (index < 0 || index >= lines.size()) return false;
        lines.set(index, line == null ? "" : line);
        return true;
    }

    public boolean removeLine(int index) {
        if (index < 0 || index >= lines.size()) return false;
        lines.remove(index);
        return true;
    }

    public void setLineSpacing(double lineSpacing) { this.lineSpacing = Math.max(0.1D, lineSpacing); }
    public void setViewDistance(double viewDistance) { this.viewDistance = Math.max(4.0D, viewDistance); }
    public void setInternal(boolean internal) { this.internal = internal; }
    public void setScale(float scale) { this.scale = Math.clamp(scale, 0.25F, 10F); }
    public void setBillboard(Billboard billboard) { this.billboard = billboard == null ? Billboard.CENTER : billboard; }
    public void setDoubleSided(boolean doubleSided) { this.doubleSided = doubleSided; }

    /** Only fixed holograms need it, the others turn to face you anyway. */
    public boolean showsBack() { return doubleSided && billboard == Billboard.FIXED; }

    /** The line's copy on the back. */
    public int backEntityId(int line) { return baseEntityId + MAX_LINES + line; }

    public void setRotation(float yaw, float pitch) {
        this.yaw = Location.normalizeYaw(yaw);
        this.pitch = Math.clamp(pitch, -90F, 90F);
    }

    public boolean isFlat() { return billboard == Billboard.FIXED && pitch <= -89F; }

    public void setViewerLines(BiFunction<Player, String, String> viewerLines) { this.viewerLines = viewerLines; }

    public UUID backUuid(int line) {
        return UUID.nameUUIDFromBytes(("holo:" + id + ":back:" + line).getBytes());
    }

    public UUID lineUuid(int line) {
        return UUID.nameUUIDFromBytes(("holo:" + id + ":" + line).getBytes());
    }
}
