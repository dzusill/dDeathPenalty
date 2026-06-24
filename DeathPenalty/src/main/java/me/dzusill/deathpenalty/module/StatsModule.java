package me.dzusill.deathpenalty.module;

import org.bukkit.scheduler.BukkitTask;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.config.ConfigManager;
import me.dzusill.core.module.AbstractModule;
import me.dzusill.core.scheduler.SchedulerService;
import me.dzusill.deathpenalty.config.DeathPenaltyConfig;
import me.dzusill.deathpenalty.stats.StatsService;

/** Owns the {@link StatsService}: loads it, schedules periodic async flushes, and flushes once on shutdown. */
public final class StatsModule extends AbstractModule {

    private StatsService stats;
    private BukkitTask flushTask;

    public StatsModule(CorePlugin plugin) {
        super(plugin);
    }

    @Override
    public String name() {
        return "Stats";
    }

    @Override
    public void onEnable() {
        this.stats = new StatsService(plugin);
        provide(StatsService.class, stats);

        DeathPenaltyConfig config = service(ConfigManager.class).get(DeathPenaltyConfig.class);
        SchedulerService scheduler = service(SchedulerService.class);
        long intervalTicks = config.statsSaveIntervalSeconds() * 20L;
        this.flushTask = scheduler.repeatingAsync(stats::flush, intervalTicks, intervalTicks);
    }

    @Override
    public void onDisable() {
        if (flushTask != null) {
            flushTask.cancel();
        }
        if (stats != null) {
            stats.flush();
        }
    }
}
