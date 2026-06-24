package me.dzusill.deathpenalty.penalty;

import java.util.List;

/**
 * An immutable, fully-resolved snapshot of the penalty settings that apply to one death — already merged across the
 * {@code default}, per-world and per-group layers by {@link ProfileResolver}. The listener/engine consumes this and
 * never touches raw config again.
 */
public record PenaltyProfile(boolean enabled, Money money, Exp exp, Items items, Respawn respawn,
        MonsterConfig monster, MoneyItem moneyItem, List<String> commands) {

    public enum MoneyMode {
        PERCENT, FIXED
    }

    public enum ItemMode {
        VANILLA, KEEP, CLEAR, RANDOM_DROP, RANDOM_DELETE
    }

    public record Money(boolean enabled, MoneyMode mode, double amount, double min, double max, double pvpMultiplier) {
    }

    public record Exp(boolean enabled, boolean keep, int loseLevels) {
    }

    public record Items(ItemMode mode, int randomCount) {
    }

    public record Respawn(double setHealth, int setFood, List<String> potionEffects) {
    }

    public record MobEntry(String type, int count, boolean equipGear, boolean targetPlayer) {
    }

    public record MonsterConfig(boolean enabled, List<MobEntry> mobs) {
    }

    public record MoneyItem(boolean enabled, String material, double currencyPerItem, int fixedCount) {
    }
}
