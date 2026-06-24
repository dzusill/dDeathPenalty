package me.dzusill.deathpenalty.penalty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permissible;

import me.dzusill.deathpenalty.config.DeathPenaltyConfig;
import me.dzusill.deathpenalty.penalty.PenaltyProfile.ItemMode;
import me.dzusill.deathpenalty.penalty.PenaltyProfile.MoneyMode;

/**
 * Resolves the effective {@link PenaltyProfile} for a given player and world by deep-merging three config layers, most
 * specific winning: {@code groups.<group>} over {@code worlds.<world>} over {@code default}. Also evaluates the
 * exempt/ignore bypass permissions.
 */
public final class ProfileResolver {

    public static final String PERM_GROUP_PREFIX = "deathpenalty.group.";
    public static final String PERM_EXEMPT = "deathpenalty.exempt";
    public static final String PERM_IGNORE = "deathpenalty.ignore";

    private final DeathPenaltyConfig config;

    public ProfileResolver(DeathPenaltyConfig config) {
        this.config = config;
    }

    /** @return true if the plugin should do nothing at all for this player in this world. */
    public boolean isIgnored(Permissible player, String world) {
        return hasExplicit(player, PERM_IGNORE) || hasExplicit(player, PERM_IGNORE + "." + world);
    }

    /** @return true if the player keeps everything for free in this world. */
    public boolean isExempt(Permissible player, String world) {
        return hasExplicit(player, PERM_EXEMPT) || hasExplicit(player, PERM_EXEMPT + "." + world);
    }

    /**
     * Returns true only when a permission plugin (or attachment) has EXPLICITLY granted this node.
     * Plain hasPermission() falls back to isOp() for unregistered nodes, which would incorrectly
     * treat every OP as ignored/exempt even without a permission plugin.
     */
    private static boolean hasExplicit(Permissible player, String perm) {
        return player.isPermissionSet(perm) && player.hasPermission(perm);
    }

    /**
     * Builds the merged profile. Layers that are absent are simply skipped; the bundled {@code default} section always
     * backs the lookup, and hard-coded fallbacks guard a malformed/missing default.
     */
    public PenaltyProfile resolve(Player player, String world) {
        List<ConfigurationSection> layers = new ArrayList<>();
        ConfigurationSection group = groupSection(player);
        if (group != null) {
            layers.add(group);
        }
        ConfigurationSection worldSection = config.raw().getConfigurationSection("worlds." + world);
        if (worldSection != null) {
            layers.add(worldSection);
        }
        ConfigurationSection defaults = config.raw().getConfigurationSection("default");
        if (defaults != null) {
            layers.add(defaults);
        }

        boolean enabled = bool(layers, "enabled", true);

        PenaltyProfile.Money money = new PenaltyProfile.Money(bool(layers, "money.enabled", true),
                moneyMode(string(layers, "money.mode", "PERCENT")), dbl(layers, "money.amount", 0.0),
                dbl(layers, "money.min", 0.0), dbl(layers, "money.max", -1.0),
                dbl(layers, "money.pvp-multiplier", 1.0));

        PenaltyProfile.Exp exp = new PenaltyProfile.Exp(bool(layers, "exp.enabled", true),
                bool(layers, "exp.keep", false), integer(layers, "exp.lose-levels", -1));

        PenaltyProfile.Items items = new PenaltyProfile.Items(itemMode(string(layers, "items.mode", "VANILLA")),
                Math.max(0, integer(layers, "items.random-count", 1)));

        PenaltyProfile.Respawn respawn = new PenaltyProfile.Respawn(dbl(layers, "respawn.set-health", -1.0),
                integer(layers, "respawn.set-food", -1), stringList(layers, "respawn.potion-effects"));

        PenaltyProfile.MonsterConfig monster = new PenaltyProfile.MonsterConfig(
                bool(layers, "monster.enabled", false), mobEntries(layers));

        PenaltyProfile.MoneyItem moneyItem = new PenaltyProfile.MoneyItem(
                bool(layers, "money-item.enabled", false),
                string(layers, "money-item.material", "GOLD_INGOT"),
                dbl(layers, "money-item.currency-per-item", 100.0),
                integer(layers, "money-item.fixed-count", -1));

        List<String> commands = stringList(layers, "commands");

        return new PenaltyProfile(enabled, money, exp, items, respawn, monster, moneyItem, commands);
    }

    private ConfigurationSection groupSection(Player player) {
        ConfigurationSection groups = config.raw().getConfigurationSection("groups");
        if (groups == null) {
            return null;
        }
        for (String name : groups.getKeys(false)) {
            if (player.hasPermission(PERM_GROUP_PREFIX + name)) {
                return groups.getConfigurationSection(name);
            }
        }
        return null;
    }

    // --- layered readers: first layer that defines the path wins ---

    private static boolean bool(List<ConfigurationSection> layers, String path, boolean def) {
        for (ConfigurationSection layer : layers) {
            if (layer.isSet(path)) {
                return layer.getBoolean(path, def);
            }
        }
        return def;
    }

    private static double dbl(List<ConfigurationSection> layers, String path, double def) {
        for (ConfigurationSection layer : layers) {
            if (layer.isSet(path)) {
                return layer.getDouble(path, def);
            }
        }
        return def;
    }

    private static int integer(List<ConfigurationSection> layers, String path, int def) {
        for (ConfigurationSection layer : layers) {
            if (layer.isSet(path)) {
                return layer.getInt(path, def);
            }
        }
        return def;
    }

    private static String string(List<ConfigurationSection> layers, String path, String def) {
        for (ConfigurationSection layer : layers) {
            if (layer.isSet(path)) {
                return layer.getString(path, def);
            }
        }
        return def;
    }

    private static List<String> stringList(List<ConfigurationSection> layers, String path) {
        for (ConfigurationSection layer : layers) {
            if (layer.isSet(path)) {
                return layer.getStringList(path);
            }
        }
        return List.of();
    }

    private static MoneyMode moneyMode(String raw) {
        try {
            return MoneyMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return MoneyMode.PERCENT;
        }
    }

    private static ItemMode itemMode(String raw) {
        try {
            return ItemMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return ItemMode.VANILLA;
        }
    }

    private static List<PenaltyProfile.MobEntry> mobEntries(List<ConfigurationSection> layers) {
        for (ConfigurationSection layer : layers) {
            if (layer.isSet("monster.mobs")) {
                return layer.getMapList("monster.mobs").stream()
                        .map(m -> new PenaltyProfile.MobEntry(
                                mapStr(m, "type", "ZOMBIE"),
                                Math.max(1, mapInt(m, "count", 1)),
                                mapBool(m, "equip-victim-gear", false),
                                mapBool(m, "target-player", false)))
                        .toList();
            }
        }
        return List.of();
    }

    private static String mapStr(Map<?, ?> m, String key, String def) {
        Object v = m.get(key);
        return v instanceof String s ? s : def;
    }

    private static int mapInt(Map<?, ?> m, String key, int def) {
        Object v = m.get(key);
        return v instanceof Number n ? n.intValue() : def;
    }

    private static boolean mapBool(Map<?, ?> m, String key, boolean def) {
        Object v = m.get(key);
        return v instanceof Boolean b ? b : def;
    }
}
