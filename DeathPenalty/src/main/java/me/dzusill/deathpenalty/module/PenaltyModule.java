package me.dzusill.deathpenalty.module;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.config.ConfigManager;
import me.dzusill.core.event.ListenerRegistry;
import me.dzusill.core.hook.HookManager;
import me.dzusill.core.message.MessageService;
import me.dzusill.core.module.AbstractModule;
import me.dzusill.core.scheduler.SchedulerService;
import me.dzusill.deathpenalty.config.DeathPenaltyConfig;
import me.dzusill.deathpenalty.listener.DeathListener;
import me.dzusill.deathpenalty.listener.RespawnListener;
import me.dzusill.deathpenalty.penalty.EconomyService;
import me.dzusill.deathpenalty.penalty.PenaltyService;
import me.dzusill.deathpenalty.penalty.ProfileResolver;
import me.dzusill.deathpenalty.stats.StatsService;

/** Builds the penalty engine and registers the death/respawn listeners. Depends on every prior module's services. */
public final class PenaltyModule extends AbstractModule {

    public PenaltyModule(CorePlugin plugin) {
        super(plugin);
    }

    @Override
    public String name() {
        return "Penalty";
    }

    @Override
    public void onEnable() {
        DeathPenaltyConfig config = service(ConfigManager.class).get(DeathPenaltyConfig.class);
        ProfileResolver resolver = new ProfileResolver(config);

        PenaltyService penalty = new PenaltyService(plugin, config, resolver, service(EconomyService.class),
                service(StatsService.class), service(MessageService.class), service(SchedulerService.class),
                service(HookManager.class));

        ListenerRegistry listeners = service(ListenerRegistry.class);
        listeners.register(new DeathListener(plugin, penalty), new RespawnListener(plugin, penalty));
    }
}
