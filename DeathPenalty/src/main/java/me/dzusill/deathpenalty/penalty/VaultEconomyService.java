package me.dzusill.deathpenalty.penalty;

import org.bukkit.OfflinePlayer;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;

/**
 * {@link EconomyService} backed by Vault. The {@link Economy} provider is nullable: when Vault (or an economy plugin)
 * is absent the service degrades to a disabled no-op rather than throwing, so money penalties simply do nothing.
 */
public final class VaultEconomyService implements EconomyService {

    private final Economy economy;

    public VaultEconomyService(Economy economy) {
        this.economy = economy;
    }

    @Override
    public boolean isEnabled() {
        return economy != null;
    }

    @Override
    public double balance(OfflinePlayer player) {
        return economy == null ? 0.0 : economy.getBalance(player);
    }

    @Override
    public double withdraw(OfflinePlayer player, double amount) {
        if (economy == null || amount <= 0) {
            return 0.0;
        }
        EconomyResponse response = economy.withdrawPlayer(player, amount);
        return response != null && response.transactionSuccess() ? amount : 0.0;
    }

    @Override
    public String format(double amount) {
        return economy == null ? String.valueOf(amount) : economy.format(amount);
    }
}
