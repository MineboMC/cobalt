package net.minebo.cobalt.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class Coloring {
    private static volatile MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private static final Pattern SPIGOT_HEX = Pattern.compile("(?i)&x&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])");
    private static final Pattern HEX = Pattern.compile("(?<![<:])&?#([A-Fa-f0-9]{6})");
    private static final Pattern STRIP = Pattern.compile("§[0-9a-fk-orx]");

    /**
     * Parsed components by their source text. Components are immutable, so one can be handed to every caller.
     * Scoreboards, nametags, holograms and so on rebuild the same strings every few ticks, so most calls are hits.
     * Cleared whole once it's full, which is cheaper than tracking what's least used and fine for text like this.
     */
    private static final int CACHE_LIMIT = 8192;
    private static final Map<String, Component> COMPONENTS = new ConcurrentHashMap<>();

    /**
     * Adds a custom MiniMessage tag (e.g. <flag:us>) to everything Coloring parses.
     * Tags that render objects only survive the Component methods, not legacy strings.
     */
    public static void registerTag(TagResolver tag) {
        TagResolver current = MINI_MESSAGE.tags();
        MINI_MESSAGE = MiniMessage.builder().tags(TagResolver.resolver(current, tag)).build();
        COMPONENTS.clear(); // text parsed before may read differently now
    }

    /**
     * Legacy (&) + MiniMessage -> legacy section-sign string.
     */
    public static String translateColors(String message) {
        if (message == null) return "";
        message = legacyToMiniMessage(message);
        try {
            return LEGACY.serialize(MINI_MESSAGE.deserialize(message));
        } catch (Exception e) {
            return message;
        }
    }

    /**
     * Legacy (&) + MiniMessage -> Component.
     * Use this anywhere a Component is needed so both formats keep working.
     */
    public static Component toComponent(String message) {
        if (message == null || message.isEmpty()) return Component.empty();
        Component cached = COMPONENTS.get(message);
        if (cached != null) return cached;

        Component parsed;
        try {
            parsed = MINI_MESSAGE.deserialize(legacyToMiniMessage(message));
        } catch (Exception e) {
            parsed = Component.text(message);
        }
        if (COMPONENTS.size() >= CACHE_LIMIT) COMPONENTS.clear();
        COMPONENTS.put(message, parsed);
        return parsed;
    }

    /**
     * Strips every color/format code (legacy and MiniMessage) from the message.
     */
    public static String strip(String message) {
        if (message == null) return "";
        return STRIP.matcher(LEGACY.serialize(toComponent(message))).replaceAll("");
    }

    public static org.bukkit.Color fromHex(String hex) {
        hex = hex.replace("#", "");

        int r = Integer.parseInt(hex.substring(0, 2), 16);
        int g = Integer.parseInt(hex.substring(2, 4), 16);
        int b = Integer.parseInt(hex.substring(4, 6), 16);

        return org.bukkit.Color.fromRGB(r, g, b);
    }

    public static String legacyToMiniMessage(String text) {
        if (text == null) return "";
        // plain MiniMessage (or plain text) has nothing to convert, skip the regexes and replaces
        if (text.indexOf('&') < 0 && text.indexOf('§') < 0 && text.indexOf('#') < 0) return text;

        text = text.replace('§', '&');

        // Spigot hex: &x&R&R&G&G&B&B -> <#RRGGBB>, otherwise "&x" is left in the text.
        if (text.indexOf('&') >= 0) text = SPIGOT_HEX.matcher(text).replaceAll("<#$1$2$3$4$5$6>");

        // Hex: &#RRGGBB or bare #RRGGBB -> <#RRGGBB>.
        // The lookbehind skips hex values that are already inside a MiniMessage tag,
        // e.g. <#ff0000>, <color:#ff0000>, <gradient:#ff0000:#00ff00>.
        if (text.indexOf('#') >= 0) text = HEX.matcher(text).replaceAll("<#$1>");
        if (text.indexOf('&') < 0) return text;

        // Standard color codes
        text = text.replace("&0", "<black>");
        text = text.replace("&1", "<dark_blue>");
        text = text.replace("&2", "<dark_green>");
        text = text.replace("&3", "<dark_aqua>");
        text = text.replace("&4", "<dark_red>");
        text = text.replace("&5", "<dark_purple>");
        text = text.replace("&6", "<gold>");
        text = text.replace("&7", "<gray>");
        text = text.replace("&8", "<dark_gray>");
        text = text.replace("&9", "<blue>");
        text = text.replace("&a", "<green>");
        text = text.replace("&b", "<aqua>");
        text = text.replace("&c", "<red>");
        text = text.replace("&d", "<light_purple>");
        text = text.replace("&e", "<yellow>");
        text = text.replace("&f", "<white>");

        // Formatting codes
        text = text.replace("&k", "<obfuscated>");
        text = text.replace("&l", "<bold>");
        text = text.replace("&m", "<strikethrough>");
        text = text.replace("&n", "<underlined>");
        text = text.replace("&o", "<italic>");
        text = text.replace("&r", "<reset>");

        return text;
    }
}