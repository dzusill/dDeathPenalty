package me.dzusill.deathpenalty.hook;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;

/**
 * Owns the custom WorldGuard {@code death-penalty} {@link StateFlag}. Custom flags must be registered during
 * {@code onLoad()} (before WorldGuard finishes enabling), so {@link #register()} is called from the plugin's
 * {@code onLoad}, guarded by a WorldGuard-present check. All references to the WorldGuard API live in method bodies, so
 * this class can be loaded even when WorldGuard is absent without resolving those types.
 */
public final class WorldGuardFlags {

    /** {@code true} by default, so regions allow penalties unless an admin sets the flag to DENY. */
    public static StateFlag DEATH_PENALTY;

    private WorldGuardFlags() {
    }

    public static void register() {
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        try {
            StateFlag flag = new StateFlag("death-penalty", true);
            registry.register(flag);
            DEATH_PENALTY = flag;
        } catch (FlagConflictException ex) {
            // Another plugin already registered a flag with this name — reuse it if compatible.
            Flag<?> existing = registry.get("death-penalty");
            if (existing instanceof StateFlag stateFlag) {
                DEATH_PENALTY = stateFlag;
            }
        }
    }
}
