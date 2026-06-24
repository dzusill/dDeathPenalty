package me.dzusill.deathpenalty.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PlayerDeathEvent;

import me.dzusill.core.CorePlugin;
import me.dzusill.core.event.CoreListener;
import me.dzusill.deathpenalty.penalty.PenaltyService;

/** Applies the death penalty when a player dies. */
public final class DeathListener extends CoreListener {

    private final PenaltyService penalty;

    public DeathListener(CorePlugin plugin, PenaltyService penalty) {
        super(plugin);
        this.penalty = penalty;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerDeath(PlayerDeathEvent event) {
        penalty.handleDeath(event);
    }
}
