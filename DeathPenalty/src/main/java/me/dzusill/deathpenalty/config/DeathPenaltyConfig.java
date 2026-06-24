package me.dzusill.deathpenalty.config;

import org.bukkit.plugin.Plugin;

import me.dzusill.core.config.AbstractConfig;

/**
 * Typed wrapper over {@code config.yml}. The {@code worlds} and {@code groups} sections are declared as
 * <em>ignored</em> so the framework's resource-sync never merges defaults into (or otherwise rewrites) the dynamic,
 * server-owned world/group overrides on reload.
 */
public final class DeathPenaltyConfig extends AbstractConfig {

    public DeathPenaltyConfig(Plugin plugin) {
        super(plugin, "config.yml", "config.yml", "worlds", "groups");
    }

    public int statsSaveIntervalSeconds() {
        return Math.max(30, raw().getInt("settings.stats-save-interval-seconds", 300));
    }

    public boolean ignoreOps() {
        return raw().getBoolean("settings.ignore-ops", false);
    }
}
