package me.dzusill.deathpenalty.module;

import java.util.Optional;

import org.bukkit.Bukkit;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.hook.HookManager;
import me.dzusill.core.hook.VaultHook;
import me.dzusill.core.module.AbstractModule;
import me.dzusill.deathpenalty.hook.WorldGuardHook;
import me.dzusill.deathpenalty.papi.DpExpansion;
import me.dzusill.deathpenalty.penalty.EconomyService;
import me.dzusill.deathpenalty.penalty.NoopEconomyService;
import me.dzusill.deathpenalty.penalty.VaultEconomyService;
import me.dzusill.deathpenalty.stats.StatsService;

/**
 * Wires optional integrations: Vault (economy), WorldGuard (region flag) and PlaceholderAPI (own expansion). All
 * soft-dependency types are touched only inside branches guarded by a presence check, so nothing links when a plugin is
 * absent.
 */
public final class IntegrationModule extends AbstractModule {

    public IntegrationModule(CorePlugin plugin) {
        super(plugin);
    }

    @Override
    public String name() {
        return "Integrations";
    }

    @Override
    public void onEnable() {
        HookManager hooks = new HookManager(plugin);
        Optional<VaultHook> vault = hooks.register("Vault", VaultHook::new);
        hooks.register("WorldGuard", WorldGuardHook::new);
        provide(HookManager.class, hooks);

        EconomyService economy = vault.isPresent() ? new VaultEconomyService(vault.get().economy())
                : new NoopEconomyService();
        provide(EconomyService.class, economy);

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new DpExpansion(plugin, service(StatsService.class)).register();
            plugin.getLogger().info("Registered PlaceholderAPI expansion 'dp'.");
        }
    }
}
