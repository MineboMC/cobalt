package net.minebo.cobalt.service.hologram;

import org.bukkit.Material;

/**
 * One rendered line. Text by default; {@code #item: DIAMOND} floats an item and {@code #block: STONE} a block.
 * A line with an unknown material stays text, so a typo shows up on the hologram instead of vanishing.
 */
public record HologramLine(Type type, String text, Material material) {

    public enum Type { TEXT, ITEM, BLOCK }

    public static HologramLine parse(String raw) {
        String line = raw == null ? "" : raw;
        String lower = line.trim().toLowerCase();
        if (lower.startsWith("#item:")) {
            Material material = Material.matchMaterial(line.trim().substring(6).trim());
            if (material != null && material.isItem() && !material.isAir()) return new HologramLine(Type.ITEM, line, material);
        } else if (lower.startsWith("#block:")) {
            Material material = Material.matchMaterial(line.trim().substring(7).trim());
            if (material != null && material.isBlock() && !material.isAir()) return new HologramLine(Type.BLOCK, line, material);
        }
        return new HologramLine(Type.TEXT, line, null);
    }

    public boolean isText() {
        return type == Type.TEXT;
    }
}
