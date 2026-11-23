package net.minebo.cobalt.util;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;

@Setter
@Getter
@AllArgsConstructor
public class FastLocation {

    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private String worldName;

    public FastLocation(Location location) {
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
        this.yaw = location.getYaw();
        this.pitch = location.getPitch();
        World world = location.getWorld();
        this.worldName = (world != null) ? world.getName() : null;
    }

    public Location toBukkitLocation() {
        return new Location(
                Bukkit.getWorld(Objects.requireNonNull(worldName, "worldName must not be null")),
                x,
                y,
                z,
                yaw,
                pitch
        );
    }

    public FastLocation fromBukkitLocation(Location location) {
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
        this.yaw = location.getYaw();
        this.pitch = location.getPitch();
        World world = location.getWorld();
        this.worldName = (world != null) ? world.getName() : null;
        return this;
    }

    public static String describe(Location location) {
        return location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
    }

}
