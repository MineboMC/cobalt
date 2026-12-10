package net.minebo.cobalt.util;

/**
 * Progress bars for lore and chat, in MiniMessage.
 * <pre>
 * ProgressBar.of(45, 100)          -> [||||||||||||||||||||||||||||||||||||||||] 45%   (green then red)
 * ProgressBar.bar(45, 100, 20, '|', "<green>", "<gray>")  -> just the bar, your own colors
 * </pre>
 * A max of zero or less counts as complete.
 */
public final class ProgressBar {

    public static final int DEFAULT_BARS = 40;
    public static final char DEFAULT_SYMBOL = '|';
    public static final String DONE = "<#2bb743>";
    public static final String REMAINING = "<#ff3d43>";
    public static final String FRAME = "<dark_gray>";

    private ProgressBar() {}

    /** The full bar, framed in brackets with the percentage after it. */
    public static String of(double current, double max) {
        return of(current, max, DEFAULT_BARS);
    }

    public static String of(double current, double max, int bars) {
        return FRAME + "[" + bar(current, max, bars, DEFAULT_SYMBOL, DONE, REMAINING) + FRAME + "] <white>" + percent(current, max) + "%";
    }

    /** The full bar for a 0-1 progress. */
    public static String of(double progress) {
        return of(progress, 1);
    }

    /** Only the bar. {@code done} and {@code remaining} go in front of each half as-is (MiniMessage tags or legacy codes). */
    public static String bar(double current, double max, int bars, char symbol, String done, String remaining) {
        bars = Math.max(0, bars);
        int filled = filled(current, max, bars);
        String piece = String.valueOf(symbol);
        return done + piece.repeat(filled) + remaining + piece.repeat(bars - filled);
    }

    /** 0-100, rounded down so 99.9% never shows as done. */
    public static int percent(double current, double max) {
        if (max <= 0) return 100;
        return (int) Math.clamp(current / max * 100, 0, 100);
    }

    private static int filled(double current, double max, int bars) {
        if (max <= 0) return bars;
        return (int) (bars * Math.clamp(current / max, 0, 1));
    }
}
