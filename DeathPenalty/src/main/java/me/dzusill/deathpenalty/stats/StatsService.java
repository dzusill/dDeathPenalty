package me.dzusill.deathpenalty.stats;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;

import me.dzusill.core.config.Config;
import me.dzusill.core.service.Service;

/**
 * In-memory, thread-safe death-stat store backed by a flat {@code stats.yml}. Writes accumulate in the cache and are
 * flushed to disk on a timer (and on shutdown) so a death never blocks on file I/O. Leaderboards are computed from the
 * cache on demand.
 */
public final class StatsService implements Service {

    private static final String ROOT = "stats";

    private final Plugin plugin;
    private final Map<UUID, PlayerStats> cache = new ConcurrentHashMap<>();
    private Config config;

    public StatsService(Plugin plugin) {
        this.plugin = plugin;
        this.config = Config.loadConfig(plugin, "stats.yml", "stats.yml");
        loadFromDisk();
    }

    private void loadFromDisk() {
        cache.clear();
        ConfigurationSection root = config.getConfigurationSection(ROOT);
        if (root == null) {
            return;
        }
        for (String key : root.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            ConfigurationSection sec = root.getConfigurationSection(key);
            if (sec == null) {
                continue;
            }
            PlayerStats stats = new PlayerStats(uuid, sec.getString("name", key));
            Map<String, Double> perWorld = new HashMap<>();
            ConfigurationSection worlds = sec.getConfigurationSection("worlds");
            if (worlds != null) {
                for (String world : worlds.getKeys(false)) {
                    perWorld.put(world, worlds.getDouble(world));
                }
            }
            stats.restore(sec.getInt("deaths"), sec.getDouble("money-lost"), perWorld);
            cache.put(uuid, stats);
        }
    }

    /** Records one death for the player, updating the in-memory cache (persisted on the next flush). */
    public void recordDeath(UUID uuid, String name, String world, double moneyLost) {
        PlayerStats stats = cache.computeIfAbsent(uuid, id -> new PlayerStats(id, name));
        stats.name(name);
        stats.addDeath(world, moneyLost);
    }

    public PlayerStats get(UUID uuid) {
        return cache.get(uuid);
    }

    public int deaths(UUID uuid) {
        PlayerStats stats = cache.get(uuid);
        return stats == null ? 0 : stats.deaths();
    }

    public double moneyLost(UUID uuid) {
        PlayerStats stats = cache.get(uuid);
        return stats == null ? 0.0 : stats.totalMoneyLost();
    }

    public double totalMoneyLostInWorld(String world) {
        return cache.values().stream().mapToDouble(s -> s.moneyLostInWorld(world)).sum();
    }

    public List<PlayerStats> topDeaths(int limit) {
        return cache.values().stream().sorted(Comparator.comparingInt(PlayerStats::deaths).reversed()).limit(limit)
                .toList();
    }

    public List<PlayerStats> topMoneyLost(int limit) {
        return cache.values().stream().sorted(Comparator.comparingDouble(PlayerStats::totalMoneyLost).reversed())
                .limit(limit).toList();
    }

    /** Rewrites {@code stats.yml} from the current cache. Safe to call off the main thread. */
    public synchronized void flush() {
        config.set(ROOT, null);
        for (PlayerStats stats : cache.values()) {
            String base = ROOT + "." + stats.uuid();
            config.set(base + ".name", stats.name());
            config.set(base + ".deaths", stats.deaths());
            config.set(base + ".money-lost", stats.totalMoneyLost());
            for (Map.Entry<String, Double> entry : stats.moneyLostByWorld().entrySet()) {
                config.set(base + ".worlds." + entry.getKey(), entry.getValue());
            }
        }
        config.save();
    }
}
