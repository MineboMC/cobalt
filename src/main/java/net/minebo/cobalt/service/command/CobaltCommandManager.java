package net.minebo.cobalt.service.command;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.BukkitCommandExecutionContext;
import co.aikar.commands.CommandCompletionContext;
import co.aikar.commands.CommandIssuer;
import co.aikar.commands.CommandParameter;
import co.aikar.commands.PaperCommandManager;
import co.aikar.commands.RegisteredCommand;
import net.minebo.cobalt.service.command.flag.CommandFlags;
import net.minebo.cobalt.service.command.flag.FlagSpec;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * ACF has no command flags of its own, so this adds the hooks {@link CommandFlags} needs: flags
 * typed anywhere in the command reach the {@code CommandFlags} parameter, and the {@code @flags}
 * completion knows which flags the command accepts.
 */
public class CobaltCommandManager extends PaperCommandManager {

    private final Map<RegisteredCommand<?>, FlagSpec> flagSpecs = Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<CommandCompletionContext<?>, FlagSpec> completing = Collections.synchronizedMap(new WeakHashMap<>());

    public CobaltCommandManager(Plugin plugin) {
        super(plugin);
    }

    @Override
    public RegisteredCommand<?> createRegisteredCommand(BaseCommand command, String cmdName, Method method, String prefSubCommand) {
        RegisteredCommand<?> registered = super.createRegisteredCommand(command, cmdName, method, prefSubCommand);
        FlagSpec spec = FlagSpec.of(method);
        if (spec != null) {
            flagSpecs.put(registered, spec);
        }
        return registered;
    }

    @Override
    public BukkitCommandExecutionContext createCommandContext(RegisteredCommand command, CommandParameter parameter, CommandIssuer sender,
                                                              List<String> args, int i, Map<String, Object> passedArgs) {
        // args is the live list the parameters consume from. With the flags moved to the end, the
        // other parameters never see them and the trailing CommandFlags parameter picks them up.
        FlagSpec spec = flagSpecs.get(command);
        if (spec != null && spec.last()) {
            spec.moveFlagsToEnd(args);
        }
        return super.createCommandContext(command, parameter, sender, args, i, passedArgs);
    }

    @Override
    public BukkitCommandCompletionContext createCompletionContext(RegisteredCommand command, CommandIssuer sender,
                                                                  String input, String config, String[] args) {
        BukkitCommandCompletionContext context = super.createCompletionContext(command, sender, input, config, args);
        FlagSpec spec = flagSpecs.get(command);
        if (spec != null) {
            completing.put(context, spec);
        }
        return context;
    }

    /** The flags accepted by the command being completed, or null if it takes none. */
    public FlagSpec getFlagSpec(CommandCompletionContext<?> context) {
        return completing.get(context);
    }
}
