package me.dzusill.deathpenalty.hook;

import org.bukkit.Location;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;

import me.dzusill.core.hook.PluginHook;

/**
 * Optional WorldGuard integration. Queries the custom {@code death-penalty} region flag at the death location: when a
 * region sets it to DENY, the penalty is skipped. Registered lazily by {@link me.dzusill.core.hook.HookManager}, so the
 * WorldGuard API types it imports are only linked when WorldGuard is actually installed.
 */
public final class WorldGuardHook extends PluginHook {

    public WorldGuardHook() {
        super("WorldGuard");
    }

    @Override
    protected void setup() {
        // Nothing to cache eagerly; the region container is fetched per query.
    }

    /**
     * @return {@code true} if penalties are allowed at this location (no DENY flag), {@code false} to skip them
     */
    public boolean allows(Location location) {
        if (WorldGuardFlags.DEATH_PENALTY == null || location.getWorld() == null) {
            return true;
        }
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionQuery query = container.createQuery();
        StateFlag.State state = query.queryState(BukkitAdapter.adapt(location), (RegionAssociable) null,
                WorldGuardFlags.DEATH_PENALTY);
        return state != StateFlag.State.DENY;
    }
}
