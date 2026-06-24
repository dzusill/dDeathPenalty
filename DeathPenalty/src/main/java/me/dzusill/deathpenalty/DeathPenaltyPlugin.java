package me.dzusill.deathpenalty;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.module.CoreModule;
import me.dzusill.deathpenalty.hook.WorldGuardFlags;
import me.dzusill.deathpenalty.module.CommandModule;
import me.dzusill.deathpenalty.module.FoundationModule;
import me.dzusill.deathpenalty.module.IntegrationModule;
import me.dzusill.deathpenalty.module.PenaltyModule;
import me.dzusill.deathpenalty.module.StatsModule;

/**
 * Punishment-style death penalty plugin built on DzusillCore. Module order is startup order: shared services first,
 * then stats, integrations, the penalty engine, and finally commands.
 *
 * <p>
 * Not {@code final}: MockBukkit subclasses the main class in tests.
 * </p>
 */
public class DeathPenaltyPlugin extends CorePlugin {

    @Override
    protected CoreModule[] modules() {
        return new CoreModule[]{new FoundationModule(this), new StatsModule(this), new IntegrationModule(this),
                new PenaltyModule(this), new CommandModule(this)};
    }

    /**
     * WorldGuard custom flags must be registered before WorldGuard finishes enabling, i.e. during {@code onLoad}. The
     * presence check keeps the WorldGuard classes from linking when it isn't installed.
     */
    @Override
    public void onLoad() {
        if (getServer().getPluginManager().getPlugin("WorldGuard") != null) {
            WorldGuardFlags.register();
        }
    }
}
