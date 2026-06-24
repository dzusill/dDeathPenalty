package me.dzusill.deathpenalty.penalty;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;

import me.dzusill.deathpenalty.penalty.PenaltyProfile.MoneyMode;

/** Covers the money calculation in {@link PenaltyService#applyMoney}, the only non-trivial arithmetic in the engine. */
class PenaltyServiceTest {

    private ServerMock server;
    private PenaltyService service;
    private FakeEconomy economy;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        economy = new FakeEconomy(1000.0, true);
        // Only the economy dependency is exercised by applyMoney.
        service = new PenaltyService(null, null, null, economy, null, null, null, null);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void percentMode_takesPercentageOfBalance() {
        double lost = service.applyMoney(player(), money(MoneyMode.PERCENT, 10, 0, -1, 1.0), false);
        assertEquals(100.0, lost, 1e-9);
        assertEquals(100.0, economy.lastWithdraw, 1e-9);
    }

    @Test
    void fixedMode_takesFlatAmount() {
        double lost = service.applyMoney(player(), money(MoneyMode.FIXED, 50, 0, -1, 1.0), false);
        assertEquals(50.0, lost, 1e-9);
    }

    @Test
    void pvpMultiplier_appliesOnlyWhenKilledByPlayer() {
        PenaltyProfile.Money money = money(MoneyMode.FIXED, 50, 0, -1, 2.0);
        assertEquals(50.0, service.applyMoney(player(), money, false), 1e-9);
        assertEquals(100.0, service.applyMoney(player(), money, true), 1e-9);
    }

    @Test
    void maxClampsLoss() {
        double lost = service.applyMoney(player(), money(MoneyMode.PERCENT, 50, 0, 200, 1.0), false);
        assertEquals(200.0, lost, 1e-9);
    }

    @Test
    void minFloorsLoss() {
        double lost = service.applyMoney(player(), money(MoneyMode.FIXED, 5, 20, -1, 1.0), false);
        assertEquals(20.0, lost, 1e-9);
    }

    @Test
    void cannotTakeMoreThanBalance() {
        double lost = service.applyMoney(player(), money(MoneyMode.FIXED, 5000, 0, -1, 1.0), false);
        assertEquals(1000.0, lost, 1e-9);
    }

    @Test
    void disabledEconomy_takesNothing() {
        PenaltyService disabled = new PenaltyService(null, null, null, new FakeEconomy(1000, false), null, null, null, null);
        assertEquals(0.0, disabled.applyMoney(player(), money(MoneyMode.PERCENT, 50, 0, -1, 1.0), false), 1e-9);
    }

    private Player player() {
        return server.addPlayer();
    }

    private static PenaltyProfile.Money money(MoneyMode mode, double amount, double min, double max, double pvp) {
        return new PenaltyProfile.Money(true, mode, amount, min, max, pvp);
    }

    /** Minimal {@link EconomyService} stub: fixed balance, records the last withdrawal. */
    private static final class FakeEconomy implements EconomyService {
        private final double balance;
        private final boolean enabled;
        private double lastWithdraw;

        FakeEconomy(double balance, boolean enabled) {
            this.balance = balance;
            this.enabled = enabled;
        }

        @Override
        public boolean isEnabled() {
            return enabled;
        }

        @Override
        public double balance(OfflinePlayer player) {
            return balance;
        }

        @Override
        public double withdraw(OfflinePlayer player, double amount) {
            lastWithdraw = amount;
            return amount;
        }

        @Override
        public String format(double amount) {
            return String.valueOf(amount);
        }
    }
}
