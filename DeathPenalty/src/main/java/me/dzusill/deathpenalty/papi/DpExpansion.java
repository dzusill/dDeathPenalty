package me.dzusill.deathpenalty.papi;

import java.util.List;

import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.dzusill.deathpenalty.stats.PlayerStats;
import me.dzusill.deathpenalty.stats.StatsService;

/**
 * PlaceholderAPI expansion exposing death-penalty stats. Identifier {@code dp}. Supported placeholders:
 *
 * <ul>
 * <li>{@code %dp_total_death%} — the player's death count</li>
 * <li>{@code %dp_money_lost_player%} — the player's total money lost</li>
 * <li>{@code %dp_total_money_lost_<world>%} — server-wide money lost in a world</li>
 * <li>{@code %dp_top_death_<rank>%} / {@code %dp_top_death_amount_<rank>%} — leaderboard by deaths</li>
 * <li>{@code %dp_top_money_lost_<rank>%} / {@code %dp_top_money_lost_amount_<rank>%} — leaderboard by money lost</li>
 * </ul>
 */
public final class DpExpansion extends PlaceholderExpansion {

    private static final String NONE = "-";

    private final Plugin plugin;
    private final StatsService stats;

    public DpExpansion(Plugin plugin, StatsService stats) {
        this.plugin = plugin;
        this.stats = stats;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "dp";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        String key = params.toLowerCase();

        if (key.equals("total_death")) {
            return player == null ? "0" : String.valueOf(stats.deaths(player.getUniqueId()));
        }
        if (key.equals("money_lost_player")) {
            return player == null ? "0.0" : String.valueOf(stats.moneyLost(player.getUniqueId()));
        }
        if (key.startsWith("total_money_lost_")) {
            String world = params.substring("total_money_lost_".length());
            return String.valueOf(stats.totalMoneyLostInWorld(world));
        }
        if (key.startsWith("top_death_amount_")) {
            return topDeathAmount(parseRank(key, "top_death_amount_"));
        }
        if (key.startsWith("top_death_")) {
            return topDeathName(parseRank(key, "top_death_"));
        }
        if (key.startsWith("top_money_lost_amount_")) {
            return topMoneyAmount(parseRank(key, "top_money_lost_amount_"));
        }
        if (key.startsWith("top_money_lost_")) {
            return topMoneyName(parseRank(key, "top_money_lost_"));
        }
        return null; // unknown placeholder
    }

    private String topDeathName(int rank) {
        if (rank < 1) {
            return NONE;
        }
        List<PlayerStats> top = stats.topDeaths(rank);
        return top.size() >= rank ? top.get(rank - 1).name() : NONE;
    }

    private String topDeathAmount(int rank) {
        if (rank < 1) {
            return "0";
        }
        List<PlayerStats> top = stats.topDeaths(rank);
        return top.size() >= rank ? String.valueOf(top.get(rank - 1).deaths()) : "0";
    }

    private String topMoneyName(int rank) {
        if (rank < 1) {
            return NONE;
        }
        List<PlayerStats> top = stats.topMoneyLost(rank);
        return top.size() >= rank ? top.get(rank - 1).name() : NONE;
    }

    private String topMoneyAmount(int rank) {
        if (rank < 1) {
            return "0";
        }
        List<PlayerStats> top = stats.topMoneyLost(rank);
        return top.size() >= rank ? String.valueOf(top.get(rank - 1).totalMoneyLost()) : "0";
    }

    private static int parseRank(String key, String prefix) {
        try {
            return Integer.parseInt(key.substring(prefix.length()));
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
