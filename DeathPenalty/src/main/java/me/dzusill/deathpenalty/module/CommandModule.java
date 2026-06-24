package me.dzusill.deathpenalty.module;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.command.CommandRegistry;
import me.dzusill.core.config.ConfigManager;
import me.dzusill.core.message.MessageService;
import me.dzusill.core.module.AbstractModule;
import me.dzusill.deathpenalty.command.DeathPenaltyCommand;
import me.dzusill.deathpenalty.stats.StatsService;

/** Registers {@code /deathpenalty} through the framework's {@link CommandRegistry}. */
public final class CommandModule extends AbstractModule {

    public CommandModule(CorePlugin plugin) {
        super(plugin);
    }

    @Override
    public String name() {
        return "Commands";
    }

    @Override
    public void onEnable() {
        MessageService messages = service(MessageService.class);
        CommandRegistry commands = new CommandRegistry(plugin, messages);
        provide(CommandRegistry.class, commands);

        commands.register(new DeathPenaltyCommand(service(ConfigManager.class), messages, service(StatsService.class)));
    }
}
