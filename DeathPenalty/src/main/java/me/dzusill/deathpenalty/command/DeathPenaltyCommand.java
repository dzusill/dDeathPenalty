package me.dzusill.deathpenalty.command;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import me.dzusill.core.command.CommandContext;
import me.dzusill.core.command.CommandException;
import me.dzusill.core.command.CoreCommand;
import me.dzusill.core.command.SubCommand;
import me.dzusill.core.command.argument.Arguments;
import me.dzusill.core.command.argument.types.StringArgument;
import me.dzusill.core.command.meta.CommandMeta;
import me.dzusill.core.config.ConfigManager;
import me.dzusill.core.message.MessageService;
import me.dzusill.core.message.Messages;
import me.dzusill.core.message.Placeholder;
import me.dzusill.deathpenalty.stats.StatsService;

/**
 * Root command {@code /deathpenalty} (alias {@code /dp}) routing to {@code reload} and {@code check} subcommands. Bare
 * invocation prints usage.
 */
@CommandMeta(name = "deathpenalty", aliases = {"dp"}, description = "DeathPenalty administration")
public final class DeathPenaltyCommand extends CoreCommand {

    public DeathPenaltyCommand(ConfigManager configs, MessageService messages, StatsService stats) {
        super();
        child(new ReloadSubCommand(configs, messages));
        child(new CheckSubCommand(stats));
    }

    @Override
    public void run(CommandContext context, Arguments args) {
        context.reply(Messages.INVALID_USAGE, Placeholder.of("usage", "/" + context.label() + " " + usage()));
    }

    @CommandMeta(name = "reload", permission = "deathpenalty.reload", description = "Reload the configuration")
    private static final class ReloadSubCommand extends SubCommand {

        private final ConfigManager configs;
        private final MessageService messages;

        private ReloadSubCommand(ConfigManager configs, MessageService messages) {
            super();
            this.configs = configs;
            this.messages = messages;
        }

        @Override
        public void run(CommandContext context, Arguments args) {
            try {
                configs.reload();
                messages.reload();
                context.reply(Messages.RELOAD_SUCCESS);
            } catch (Exception ex) {
                context.reply(Messages.RELOAD_FAILED);
            }
        }
    }

    @CommandMeta(name = "check", permission = "deathpenalty.check", description = "Show death-penalty stats")
    private static final class CheckSubCommand extends SubCommand {

        private final StatsService stats;

        private CheckSubCommand(StatsService stats) {
            super();
            this.stats = stats;
            optionalArg("target", new StringArgument());
        }

        @Override
        public void run(CommandContext context, Arguments args) throws CommandException {
            String requested = args.has("target") ? args.getString("target") : null;

            OfflinePlayer target;
            String display;
            if (requested != null) {
                target = Bukkit.getOfflinePlayer(requested);
                display = target.getName() != null ? target.getName() : requested;
            } else if (context.isPlayer()) {
                target = context.player();
                display = context.player().getName();
            } else {
                context.reply("check-usage", Placeholder.of("label", context.label()));
                return;
            }

            UUID id = target.getUniqueId();
            context.reply("check-header");
            context.reply("check-line", Placeholder.of("player", display).and("deaths", stats.deaths(id))
                    .and("money_lost", stats.moneyLost(id)));
        }
    }
}
