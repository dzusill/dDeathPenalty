package me.dzusill.deathpenalty.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.MockPlugin;

class StatsServiceTest {

    private MockPlugin plugin;
    private StatsService stats;

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        stats = new StatsService(plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void recordDeath_accumulatesCountAndMoney() {
        stats.recordDeath(alice, "Alice", "world", 100.0);
        stats.recordDeath(alice, "Alice", "world", 50.0);

        assertEquals(2, stats.deaths(alice));
        assertEquals(150.0, stats.moneyLost(alice), 1e-9);
    }

    @Test
    void totalMoneyLostInWorld_sumsAcrossPlayers() {
        stats.recordDeath(alice, "Alice", "world", 100.0);
        stats.recordDeath(bob, "Bob", "world", 60.0);
        stats.recordDeath(bob, "Bob", "nether", 5.0);

        assertEquals(160.0, stats.totalMoneyLostInWorld("world"), 1e-9);
    }

    @Test
    void leaderboards_areOrderedDescending() {
        stats.recordDeath(alice, "Alice", "world", 100.0);
        stats.recordDeath(alice, "Alice", "world", 100.0);
        stats.recordDeath(bob, "Bob", "world", 500.0);

        assertEquals(alice, stats.topDeaths(2).get(0).uuid());
        assertEquals(bob, stats.topMoneyLost(2).get(0).uuid());
    }

    @Test
    void flush_thenReload_persistsStats() {
        stats.recordDeath(alice, "Alice", "world", 100.0);
        stats.recordDeath(alice, "Alice", "world", 50.0);
        stats.flush();

        StatsService reloaded = new StatsService(plugin);
        assertEquals(2, reloaded.deaths(alice));
        assertEquals(150.0, reloaded.moneyLost(alice), 1e-9);
    }
}
