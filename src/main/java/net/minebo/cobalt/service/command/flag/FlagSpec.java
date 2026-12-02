package net.minebo.cobalt.service.command.flag;

import co.aikar.commands.annotation.Flags;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The flags a command method's {@link CommandFlags} parameter accepts, read from its
 * {@code @Flags} annotation.
 *
 * @param allowed lower-case flag names; empty means any {@code -letters} word counts
 * @param last    whether the parameter is the method's last, so it takes the rest of the arguments
 */
public record FlagSpec(Set<String> allowed, boolean last) {

    /** The spec for {@code method}, or null if it has no {@link CommandFlags} parameter. */
    public static FlagSpec of(Method method) {
        Parameter[] parameters = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].getType() != CommandFlags.class) {
                continue;
            }
            Flags flags = parameters[i].getAnnotation(Flags.class);
            return new FlagSpec(flags == null ? Set.of() : parseKeys(flags.value()), i == parameters.length - 1);
        }
        return null;
    }

    /** ACF writes flags as {@code key=value,key}; only the keys name command flags. */
    private static Set<String> parseKeys(String value) {
        return java.util.Arrays.stream(value.split(","))
                .map(part -> part.split("=", 2)[0].trim().toLowerCase(Locale.ROOT))
                .filter(key -> !key.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Moves every flag in {@code args} to the end, keeping the order of the other words. */
    public void moveFlagsToEnd(List<String> args) {
        List<String> flags = new ArrayList<>();
        args.removeIf(word -> CommandFlags.flagName(word, allowed) != null && flags.add(word));
        args.addAll(flags);
    }
}
