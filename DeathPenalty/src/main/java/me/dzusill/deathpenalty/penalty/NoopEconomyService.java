package me.dzusill.deathpenalty.penalty;

import org.bukkit.OfflinePlayer;

/**
 * Disabled {@link EconomyService} used when Vault (or an economy plugin) is absent. Imports no Vault types, so it can be
 * instantiated safely on a server without Vault — money penalties then simply do nothing.
 */
public final class NoopEconomyService implements EconomyService {

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public double balance(OfflinePlayer player) {
        return 0.0;
    }

    @Override
    public double withdraw(OfflinePlayer player, double amount) {
        return 0.0;
    }

    @Override
    public String format(double amount) {
        return String.valueOf(amount);
    }
}
