package net.minebo.cobalt.util;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class Formatting {

    // Strings
    public static String fixCapitalization(String input) {
        if (input == null || input.isEmpty()) return input;

        String[] words = input.toLowerCase().split("\\s+");
        StringBuilder capitalized = new StringBuilder();

        for (String word : words) {
            if (!word.isEmpty()) {
                capitalized.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1))
                        .append(" ");
            }
        }

        return capitalized.toString().trim();
    }

    // Small text

    /** Wrap text in these to keep it out of {@link #smallText(String)}, e.g. player names. The markers are removed. */
    public static final String NO_SMALL_START = "<nosmall>";
    public static final String NO_SMALL_END = "</nosmall>";
    /** Wrap text in these to make just that part small with {@link #smallTags(String)}. {@link #smallText(String)} drops them. */
    public static final String SMALL_START = "<small>";
    public static final String SMALL_END = "</small>";

    private static final Map<Character, Character> SMALL = new HashMap<>();
    private static final String SMALL_FROM = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL_TO = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀѕᴛᴜᴠᴡхʏᴢ";
    private static final String LEGACY_CODES = "0123456789abcdefklmnorxABCDEFKLMNORX";
    private static final String HEX = "0123456789abcdefABCDEF";
    // Only real MiniMessage tag names count, so text like "<Click to buy>" still gets converted.
    private static final Set<String> MINI_MESSAGE_TAGS = Set.of(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray", "grey",
            "dark_gray", "dark_grey", "blue", "green", "aqua", "red", "light_purple", "yellow", "white",
            "color", "colour", "c", "bold", "b", "italic", "i", "em", "underlined", "u", "strikethrough", "st",
            "obfuscated", "obf", "reset", "gradient", "rainbow", "transition", "hover", "click", "key", "lang",
            "tr", "translate", "lang_or", "tr_or", "translate_or", "insertion", "font", "newline", "br",
            "selector", "sel", "score", "nbt", "data", "pride", "shadow", "sprite", "head");

    static {
        for (int i = 0; i < SMALL_FROM.length(); i++) {
            SMALL.put(SMALL_FROM.charAt(i), SMALL_TO.charAt(i));
            SMALL.put(Character.toUpperCase(SMALL_FROM.charAt(i)), SMALL_TO.charAt(i));
        }
    }

    /**
     * Converts text to small caps ("Hello" -> "ʜᴇʟʟᴏ") without touching anything that isn't plain text:
     * legacy and hex color codes ({@code &a}, {@code &#FF00AA}), MiniMessage tags ({@code <red>}, {@code </bold>}),
     * placeholders ({@code {player}}, {@code %player_name%}) and anything inside {@code <nosmall>...</nosmall>}.
     * Running it twice changes nothing.
     */
    public static String smallText(String input) {
        if (input == null || input.isEmpty()) return input;
        StringBuilder out = new StringBuilder(input.length());
        int i = 0;
        while (i < input.length()) {
            int skip = protectedLength(input, i);
            if (skip > 0) {
                out.append(input, i, i + skip);
                i += skip;
            } else if (input.startsWith(NO_SMALL_START, i)) {
                int end = input.indexOf(NO_SMALL_END, i + NO_SMALL_START.length());
                if (end < 0) end = input.length();
                out.append(input, i + NO_SMALL_START.length(), end);
                i = Math.min(input.length(), end + NO_SMALL_END.length());
            } else if (input.startsWith(NO_SMALL_END, i)) {
                i += NO_SMALL_END.length();
            } else if (input.startsWith(SMALL_START, i)) {
                i += SMALL_START.length();
            } else if (input.startsWith(SMALL_END, i)) {
                i += SMALL_END.length();
            } else {
                char c = input.charAt(i++);
                out.append(SMALL.getOrDefault(c, c));
            }
        }
        return out.toString();
    }

    /**
     * Converts only the parts inside {@code <small>...</small>} (an unclosed tag runs to the end), the way
     * {@link #smallText(String)} would, and leaves the rest alone. Small and nosmall markers are removed.
     */
    public static String smallTags(String input) {
        if (input == null || input.isEmpty()) return input;
        StringBuilder out = new StringBuilder(input.length());
        int i = 0;
        while (i < input.length()) {
            int start = input.indexOf(SMALL_START, i);
            if (start < 0) {
                out.append(input, i, input.length());
                break;
            }
            out.append(input, i, start);
            int end = input.indexOf(SMALL_END, start + SMALL_START.length());
            if (end < 0) end = input.length();
            out.append(smallText(input.substring(start + SMALL_START.length(), end)));
            i = Math.min(input.length(), end + SMALL_END.length());
        }
        return out.toString().replace(SMALL_END, "").replace(NO_SMALL_START, "").replace(NO_SMALL_END, "");
    }

    /** {@link #smallText(String)} when {@code all}, otherwise {@link #smallTags(String)}. */
    public static String small(String input, boolean all) {
        return all ? smallText(input) : smallTags(input);
    }

    public static List<String> smallText(List<String> input) {
        return input.stream().map(Formatting::smallText).toList();
    }

    /** How many characters starting at {@code i} must be copied as-is, or 0 if {@code i} starts plain text. */
    private static int protectedLength(String s, int i) {
        char c = s.charAt(i);
        char next = i + 1 < s.length() ? s.charAt(i + 1) : 0;
        if ((c == '&' || c == '§') && next == '#' && isHex(s, i + 2, 6)) return 8;
        if ((c == '&' || c == '§') && next != 0 && LEGACY_CODES.indexOf(next) >= 0) return 2;
        if (c == '<') return miniMessageTagLength(s, i);
        if (c == '{') return placeholderLength(s, i, '}', false);
        if (c == '%') return placeholderLength(s, i, '%', true);
        return 0;
    }

    private static boolean isHex(String s, int from, int count) {
        if (from + count > s.length()) return false;
        for (int j = from; j < from + count; j++) if (HEX.indexOf(s.charAt(j)) < 0) return false;
        return true;
    }

    private static int miniMessageTagLength(String s, int i) {
        int close = s.indexOf('>', i + 1);
        if (close < 0 || close - i > 256) return 0;
        String inner = s.substring(i + 1, close);
        if (inner.indexOf('<') >= 0 || inner.indexOf('\n') >= 0) return 0;
        String name = inner;
        if (name.startsWith("/")) name = name.substring(1);
        if (name.startsWith("!")) name = name.substring(1);
        int colon = name.indexOf(':');
        if (colon >= 0) name = name.substring(0, colon);
        name = name.toLowerCase(Locale.ROOT);
        boolean tag = MINI_MESSAGE_TAGS.contains(name) || (name.startsWith("#") && name.length() == 7 && isHex(name, 1, 6));
        return tag ? close - i + 1 : 0;
    }

    // PlaceholderAPI identifiers always contain an underscore, which keeps "50% off, 20% more" from matching.
    private static int placeholderLength(String s, int i, char end, boolean requireUnderscore) {
        int j = i + 1;
        while (j < s.length() && (Character.isLetterOrDigit(s.charAt(j)) || "_.:-".indexOf(s.charAt(j)) >= 0)) j++;
        if (j == i + 1 || j >= s.length() || s.charAt(j) != end) return 0;
        if (requireUnderscore && s.substring(i + 1, j).indexOf('_') < 0) return 0;
        return j - i + 1;
    }

    // Numbers
    public static String addCommas(int number) {
        return NumberFormat.getNumberInstance(Locale.US).format(number);
    }

    public static String addSuffix(int number) {
        if(number == 1) return number + "st";
        if(number % 10 == 0) return number + "th";
        return number + "nd";
    }
}
