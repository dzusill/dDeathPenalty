package me.dzusill.deathpenalty.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerRespawnEvent;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.event.CoreListener;
import me.dzusill.deathpenalty.penalty.PenaltyService;

/** Applies respawn adjustments (health/food/potions) after a player respawns. */
public final class RespawnListener extends CoreListener {

    private final PenaltyService penalty;

    public RespawnListener(CorePlugin plugin, PenaltyService penalty) {
        super(plugin);
        this.penalty = penalty;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        penalty.handleRespawn(event);
    }
}
