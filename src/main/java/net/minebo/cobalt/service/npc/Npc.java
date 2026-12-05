package net.minebo.cobalt.service.npc;

import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Accessors(fluent = true)
public final class Npc {

    private final UUID id;
    private final int entityId;
    private final UUID profileId;
    private String name;
    private String displayName;
    private EntityType type;
    private String worldName;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private NpcPose pose = NpcPose.STANDING;
    private NpcSkinMode skinMode = NpcSkinMode.NONE;
    private NpcSkin skin = new NpcSkin("", "", "");
    private boolean hideName = true;
    private boolean lookAtPlayers = false;
    private double lookDistance = 8.0D;
    private double viewDistance = 30.0D;
    private final NpcEquipment equipment = new NpcEquipment();
    private final List<NpcAction> actions = new ArrayList<>();
    private final List<String> hologramLines = new ArrayList<>();

    public Npc(UUID id, int entityId, String name, EntityType type, Location location) {
        this(id, entityId, UUID.randomUUID(), name, type, location);
    }

    public Npc(UUID id, int entityId, UUID profileId, String name, EntityType type, Location location) {
        this.id = id;
        this.entityId = entityId;
        this.profileId = profileId == null ? UUID.randomUUID() : profileId;
        this.name = name == null || name.isEmpty() ? "NPC" : name;
        this.displayName = this.name;
        this.hologramLines.add(this.displayName);
        this.type = type == null ? EntityType.PLAYER : type;
        if (!isPlayerNpc()) {
            this.skinMode = NpcSkinMode.NONE;
        }
        setLocation(location);
    }

    public void setName(String name) {
        this.name = name == null || name.isEmpty() ? "NPC" : name;
    }

    public String displayName() {
        return displayName == null || displayName.isEmpty() ? name : displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null || displayName.isEmpty() ? name : displayName;
        if (hologramLines.isEmpty()) {
            hologramLines.add(this.displayName);
        }
    }

    public void setHologramLines(List<String> lines) {
        hologramLines.clear();
        if (lines != null) {
            hologramLines.addAll(lines);
        }
        if (!hologramLines.isEmpty()) {
            this.displayName = hologramLines.get(0);
        }
    }

    public void setType(EntityType type) {
        this.type = type == null ? EntityType.PLAYER : type;
        if (!isPlayerNpc()) {
            this.skinMode = NpcSkinMode.NONE;
            this.skin = new NpcSkin("", "", "");
        }
    }

    public boolean isPlayerNpc() { return type == EntityType.PLAYER; }

    public Location location() {
        World world = worldName == null ? null : Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world, x, y, z, yaw, pitch);
    }

    public void setLocation(Location location) {
        if (location == null || location.getWorld() == null) return;
        setPosition(location.getWorld().getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
    }

    /** Works even when the world isn't loaded yet; {@link #location()} resolves it once it is. */
    public void setPosition(String worldName, double x, double y, double z, float yaw, float pitch) {
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public void setPose(NpcPose pose) { this.pose = pose == null ? NpcPose.STANDING : pose; }

    public NpcSkinMode skinMode() { return isPlayerNpc() ? skinMode : NpcSkinMode.NONE; }

    public void setSkinMode(NpcSkinMode skinMode) {
        if (!isPlayerNpc()) {
            this.skinMode = NpcSkinMode.NONE;
            return;
        }
        this.skinMode = skinMode == null ? NpcSkinMode.VIEWER : skinMode;
    }

    public void setSkin(NpcSkin skin) {
        if (!isPlayerNpc()) {
            this.skin = new NpcSkin("", "", "");
            this.skinMode = NpcSkinMode.NONE;
            return;
        }
        this.skin = skin == null ? new NpcSkin("", "", "") : skin;
        if (this.skin.isEmpty()) {
            this.skinMode = NpcSkinMode.VIEWER;
        } else if (this.skinMode == NpcSkinMode.NONE) {
            this.skinMode = NpcSkinMode.FIXED;
        }
    }

    public void setHideName(boolean hideName) { this.hideName = hideName; }
    public void setLookAtPlayers(boolean lookAtPlayers) { this.lookAtPlayers = lookAtPlayers; }
    public void setLookDistance(double lookDistance) { this.lookDistance = Math.max(1.0D, lookDistance); }
    public void setViewDistance(double viewDistance) { this.viewDistance = Math.max(1.0D, viewDistance); }

    public boolean removeAction(int index) {
        if (index < 0 || index >= actions.size()) return false;
        actions.remove(index);
        return true;
    }
}