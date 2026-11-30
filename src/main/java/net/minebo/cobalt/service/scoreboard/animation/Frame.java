package net.minebo.cobalt.service.scoreboard.animation;

/**
 * One step of a {@link TextAnimation}: MiniMessage text shown for {@code delay} milliseconds.
 */
public record Frame(String text, long delay) {
}
