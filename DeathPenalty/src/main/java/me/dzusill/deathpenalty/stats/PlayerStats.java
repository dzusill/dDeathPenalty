package me.dzusill.deathpenalty.stats;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mutable per-player death statistics held in memory by {@link StatsService} and periodically flushed to
 * {@code stats.yml}.
 */
public final class PlayerStats {

    private final UUID uuid;
    private String name;
    private int deaths;
    private double totalMoneyLost;
    private final Map<String, Double> moneyLostByWorld = new HashMap<>();

    public PlayerStats(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    /** Records one death, adding the money lost to the global and per-world totals. */
    public synchronized void addDeath(String world, double moneyLost) {
        this.deaths++;
        this.totalMoneyLost += moneyLost;
        this.moneyLostByWorld.merge(world, moneyLost, Double::sum);
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void name(String name) {
        this.name = name;
    }

    public int deaths() {
        return deaths;
    }

    public double totalMoneyLost() {
        return totalMoneyLost;
    }

    public double moneyLostInWorld(String world) {
        return moneyLostByWorld.getOrDefault(world, 0.0);
    }

    public Map<String, Double> moneyLostByWorld() {
        return moneyLostByWorld;
    }

    // --- used by StatsService when loading from disk ---

    void restore(int deaths, double totalMoneyLost, Map<String, Double> perWorld) {
        this.deaths = deaths;
        this.totalMoneyLost = totalMoneyLost;
        this.moneyLostByWorld.clear();
        this.moneyLostByWorld.putAll(perWorld);
    }
}
