package net.minebo.cobalt.service.command.defaults.context;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.BukkitCommandExecutionContext;
import co.aikar.commands.BukkitCommandManager;
import net.minebo.cobalt.service.command.CobaltCommandManager;
import net.minebo.cobalt.service.command.CommonCommandContext;
import net.minebo.cobalt.service.command.flag.CommandFlags;
import net.minebo.cobalt.service.command.flag.FlagSpec;

import java.util.Collection;
import java.util.List;

public class CommandFlagsContext extends CommonCommandContext<CommandFlags> {

    public CommandFlagsContext() {
        super("flags", CommandFlags.class);
    }

    /** Takes the rest of the arguments. */
    @Override
    public CommandFlags getContext(BukkitCommandExecutionContext context) {
        String raw = context.joinArgs();
        context.getArgs().clear();
        return CommandFlags.parse(raw, context.getFlags().keySet());
    }

    /** The command's flags that haven't been typed yet. */
    @Override
    public Collection<String> getCompletions(BukkitCommandCompletionContext context) {
        if (!(context.getIssuer().getManager() instanceof CobaltCommandManager manager)) {
            return List.of();
        }
        FlagSpec spec = manager.getFlagSpec(context);
        if (spec == null) {
            return List.of();
        }
        List<String> typed = context.getArgs();
        return spec.allowed().stream()
                .map(flag -> "-" + flag)
                .filter(flag -> typed.stream().noneMatch(flag::equalsIgnoreCase))
                .sorted()
                .toList();
    }

    @Override
    public void register(BukkitCommandManager manager) {
        super.register(manager);
        manager.getCommandCompletions().setDefaultCompletion("flags", CommandFlags.class);
    }
}
