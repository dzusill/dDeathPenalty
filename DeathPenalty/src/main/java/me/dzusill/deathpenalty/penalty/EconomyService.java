package me.dzusill.deathpenalty.penalty;

import org.bukkit.OfflinePlayer;

import me.dzusill.core.service.Service;

/**
 * Thin abstraction over the economy provider. Keeps {@link PenaltyService} free of any direct Vault dependency, which
 * also lets tests inject a fake implementation without a running economy plugin.
 */
public interface EconomyService extends Service {

    /** @return whether a working economy backend is available. */
    boolean isEnabled();

    double balance(OfflinePlayer player);

    /**
     * Removes up to {@code amount} from the player's balance.
     *
     * @return the amount actually withdrawn (0 if disabled or the transaction failed)
     */
    double withdraw(OfflinePlayer player, double amount);

    /** @return a display string for an amount (currency formatting when available). */
    String format(double amount);
}
