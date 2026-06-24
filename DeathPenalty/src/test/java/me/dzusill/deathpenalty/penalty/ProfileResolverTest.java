package me.dzusill.deathpenalty.penalty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.MockPlugin;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;

import me.dzusill.deathpenalty.config.DeathPenaltyConfig;

class ProfileResolverTest {

    private ServerMock server;
    private MockPlugin plugin;
    private ProfileResolver resolver;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        resolver = new ProfileResolver(new DeathPenaltyConfig(plugin));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void defaultLayer_isUsedWhenNoOverrideApplies() {
        PlayerMock player = server.addPlayer();
        assertEquals(10.0, resolver.resolve(player, "world").money().amount(), 1e-9);
    }

    @Test
    void worldLayer_overridesDefault() {
        PlayerMock player = server.addPlayer();
        assertEquals(25.0, resolver.resolve(player, "world_nether").money().amount(), 1e-9);
    }

    @Test
    void groupLayer_overridesWorldAndDefault() {
        PlayerMock player = server.addPlayer();
        player.addAttachment(plugin, "deathpenalty.group.vip", true);
        assertEquals(5.0, resolver.resolve(player, "world_nether").money().amount(), 1e-9);
    }

    @Test
    void exemptPermission_global_andPerWorld() {
        PlayerMock global = server.addPlayer();
        global.addAttachment(plugin, ProfileResolver.PERM_EXEMPT, true);
        assertTrue(resolver.isExempt(global, "world"));

        PlayerMock perWorld = server.addPlayer();
        perWorld.addAttachment(plugin, ProfileResolver.PERM_EXEMPT + ".world_nether", true);
        assertTrue(resolver.isExempt(perWorld, "world_nether"));
        assertFalse(resolver.isExempt(perWorld, "world"));
    }

    @Test
    void ignorePermission_disablesPlugin() {
        PlayerMock player = server.addPlayer();
        assertFalse(resolver.isIgnored(player, "world"));
        player.addAttachment(plugin, ProfileResolver.PERM_IGNORE, true);
        assertTrue(resolver.isIgnored(player, "world"));
    }
}
