package me.dzusill.deathpenalty.penalty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import me.dzusill.core.hook.HookManager;
import me.dzusill.core.message.MessageService;
import me.dzusill.core.message.Placeholder;
import me.dzusill.core.scheduler.SchedulerService;
import me.dzusill.deathpenalty.config.DeathPenaltyConfig;
import me.dzusill.deathpenalty.hook.WorldGuardHook;
import me.dzusill.deathpenalty.penalty.PenaltyProfile.ItemMode;
import me.dzusill.deathpenalty.penalty.PenaltyProfile.MobEntry;
import me.dzusill.deathpenalty.penalty.PenaltyProfile.MoneyMode;
import me.dzusill.deathpenalty.penalty.PenaltyProfile.MonsterConfig;
import me.dzusill.deathpenalty.stats.StatsService;

/**
 * The death-penalty engine. Applies money/exp/item penalties and side-effects (monsters, commands) when a player dies,
 * and the respawn adjustments (health/food/potions) when they come back. All Bukkit mutation runs on the main thread
 * (death and respawn events are already main-thread).
 */
public final class PenaltyService {

    private final Plugin plugin;
    private final DeathPenaltyConfig config;
    private final ProfileResolver resolver;
    private final EconomyService economy;
    private final StatsService stats;
    private final MessageService messages;
    private final SchedulerService scheduler;
    private final HookManager hooks;

    private final Map<UUID, List<LivingEntity>> pendingTargets = new ConcurrentHashMap<>();

    public PenaltyService(Plugin plugin, DeathPenaltyConfig config, ProfileResolver resolver, EconomyService economy,
            StatsService stats, MessageService messages, SchedulerService scheduler, HookManager hooks) {
        this.plugin = plugin;
        this.config = config;
        this.resolver = resolver;
        this.economy = economy;
        this.stats = stats;
        this.messages = messages;
        this.scheduler = scheduler;
        this.hooks = hooks;
    }

    // ----------------------------------------------------------------- death

    public void handleDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        String world = player.getWorld().getName();

        if (config.ignoreOps() && player.isOp()) {
            return;
        }
        if (resolver.isIgnored(player, world)) {
            return;
        }
        if (resolver.isExempt(player, world)) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            event.setKeepLevel(true);
            event.setDroppedExp(0);
            messages.send(player, "penalty-exempt", Placeholder.of("world", world));
            return;
        }

        PenaltyProfile profile = resolver.resolve(player, world);
        if (!profile.enabled() || !regionAllows(player.getLocation())) {
            return;
        }

        // Snapshot gear before any inventory mutation, for an equipped monster.
        ItemStack[] armorSnapshot = player.getInventory().getArmorContents().clone();
        ItemStack handSnapshot = player.getInventory().getItemInMainHand().clone();

        // Clear any mobs from a previous death that the player never respawned to face.
        pendingTargets.remove(player.getUniqueId());

        boolean pvp = player.getKiller() != null;
        double moneyLost = applyMoney(player, profile.money(), pvp);
        applyMoneyItem(player.getLocation(), moneyLost, profile.moneyItem());
        applyExp(event, player, profile.exp());
        applyItems(event, player, profile.items());
        spawnMonsters(player, profile.monster(), armorSnapshot, handSnapshot);
        runCommands(player.getName(), world, moneyLost, profile.commands());

        stats.recordDeath(player.getUniqueId(), player.getName(), world, moneyLost);

        if (moneyLost > 0) {
            messages.send(player, "penalty-money", Placeholder.of("money_lost", economy.format(moneyLost)));
        }
    }

    private boolean regionAllows(Location location) {
        Optional<WorldGuardHook> wg = hooks.get(WorldGuardHook.class);
        return wg.isEmpty() || wg.get().allows(location);
    }

    double applyMoney(Player player, PenaltyProfile.Money money, boolean pvp) {
        if (!money.enabled() || !economy.isEnabled()) {
            return 0.0;
        }
        double balance = economy.balance(player);
        double amount = money.mode() == MoneyMode.PERCENT ? balance * money.amount() / 100.0 : money.amount();
        if (pvp) {
            amount *= money.pvpMultiplier();
        }
        if (money.max() >= 0) {
            amount = Math.min(amount, money.max());
        }
        amount = Math.max(amount, money.min());
        amount = Math.min(amount, balance);
        if (amount <= 0) {
            return 0.0;
        }
        return economy.withdraw(player, amount);
    }

    private void applyExp(PlayerDeathEvent event, Player player, PenaltyProfile.Exp exp) {
        if (!exp.enabled()) {
            return;
        }
        if (exp.keep()) {
            event.setKeepLevel(true);
            event.setDroppedExp(0);
            return;
        }
        int lose = exp.loseLevels();
        if (lose < 0) {
            return; // vanilla: exp drops on the ground
        }
        event.setKeepLevel(true);
        event.setDroppedExp(0);
        event.setNewExp(0);
        event.setNewTotalExp(0);
        event.setNewLevel(lose == 0 ? 0 : Math.max(0, player.getLevel() - lose));
    }

    private void applyItems(PlayerDeathEvent event, Player player, PenaltyProfile.Items items) {
        ItemMode mode = items.mode();
        if (mode == ItemMode.VANILLA) {
            return;
        }
        if (mode == ItemMode.KEEP) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            return;
        }
        if (mode == ItemMode.CLEAR) {
            event.getDrops().clear(); // keepInventory stays false -> items are destroyed
            return;
        }

        int count = Math.min(items.randomCount(), event.getDrops().size());
        if (count <= 0) {
            return;
        }
        if (mode == ItemMode.RANDOM_DELETE) {
            // Everything drops except N random stacks, which are destroyed.
            List<ItemStack> drops = event.getDrops();
            Collections.shuffle(drops, ThreadLocalRandom.current());
            for (int i = 0; i < count; i++) {
                drops.remove(drops.size() - 1);
            }
            return;
        }
        // RANDOM_DROP: keep the whole inventory, but force N random stacks onto the ground.
        event.setKeepInventory(true);
        List<ItemStack> snapshot = new ArrayList<>(event.getDrops());
        event.getDrops().clear();
        Collections.shuffle(snapshot, ThreadLocalRandom.current());
        Location loc = player.getLocation();
        for (int i = 0; i < count && i < snapshot.size(); i++) {
            ItemStack stack = snapshot.get(i);
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            removeExact(player, stack);
            loc.getWorld().dropItemNaturally(loc, stack);
        }
    }

    private static void removeExact(Player player, ItemStack stack) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (stack.equals(contents[slot])) {
                player.getInventory().setItem(slot, null);
                return;
            }
        }
    }

    private void spawnMonsters(Player player, MonsterConfig cfg, ItemStack[] armor, ItemStack hand) {
        if (!cfg.enabled() || cfg.mobs().isEmpty() || player.getWorld() == null) {
            return;
        }
        Location loc = player.getLocation();
        List<LivingEntity> targeting = new ArrayList<>();
        for (MobEntry entry : cfg.mobs()) {
            EntityType type;
            try {
                type = EntityType.valueOf(entry.type().trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Unknown monster type in config: " + entry.type());
                continue;
            }
            for (int i = 0; i < entry.count(); i++) {
                Entity entity = loc.getWorld().spawnEntity(loc, type);
                if (entity instanceof LivingEntity living) {
                    if (entry.equipGear()) {
                        equip(living, armor, hand);
                    }
                    if (entry.targetPlayer()) {
                        targeting.add(living);
                    }
                }
            }
        }
        if (!targeting.isEmpty()) {
            pendingTargets.put(player.getUniqueId(), targeting);
        }
    }

    private void applyMoneyItem(Location loc, double moneyLost, PenaltyProfile.MoneyItem cfg) {
        if (!cfg.enabled() || moneyLost <= 0 || loc.getWorld() == null) {
            return;
        }
        Material mat;
        try {
            mat = Material.valueOf(cfg.material().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Unknown money-item material: " + cfg.material());
            return;
        }
        int total = cfg.fixedCount() >= 0
                ? cfg.fixedCount()
                : (int) Math.max(1, Math.ceil(moneyLost / cfg.currencyPerItem()));
        int maxStack = mat.getMaxStackSize();
        while (total > 0) {
            int amount = Math.min(total, maxStack);
            loc.getWorld().dropItemNaturally(loc, new ItemStack(mat, amount));
            total -= amount;
        }
    }

    private static void equip(LivingEntity entity, ItemStack[] armor, ItemStack hand) {
        EntityEquipment equipment = entity.getEquipment();
        if (equipment == null) {
            return;
        }
        // armor order from getArmorContents(): boots, leggings, chestplate, helmet
        if (armor.length == 4) {
            equipment.setBoots(armor[0]);
            equipment.setLeggings(armor[1]);
            equipment.setChestplate(armor[2]);
            equipment.setHelmet(armor[3]);
        }
        if (hand != null && !hand.getType().isAir()) {
            equipment.setItemInMainHand(hand);
        }
    }

    private void runCommands(String playerName, String world, double moneyLost, List<String> commands) {
        if (commands.isEmpty()) {
            return;
        }
        String formatted = economy.format(moneyLost);
        for (String raw : commands) {
            String command = raw.replace("%player%", playerName).replace("%world%", world).replace("%money_lost%",
                    formatted);
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to run death command: " + command, ex);
            }
        }
    }

    // --------------------------------------------------------------- respawn

    public void handleRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Location respawn = event.getRespawnLocation();
        String world = respawn != null && respawn.getWorld() != null ? respawn.getWorld().getName()
                : player.getWorld().getName();
        if (resolver.isIgnored(player, world)) {
            return;
        }
        PenaltyProfile profile = resolver.resolve(player, world);
        if (!profile.enabled()) {
            return;
        }
        PenaltyProfile.Respawn respawnProfile = profile.respawn();
        // Apply one tick later so it lands after the player is fully respawned.
        scheduler.later(() -> applyRespawn(player, respawnProfile), 1L);

        List<LivingEntity> mobs = pendingTargets.remove(player.getUniqueId());
        if (mobs != null) {
            scheduler.later(() -> {
                if (!player.isOnline()) {
                    return;
                }
                for (LivingEntity mob : mobs) {
                    if (mob instanceof Mob m && m.isValid() && !m.isDead()) {
                        m.setTarget(player);
                    }
                }
            }, 1L);
        }
    }

    void applyRespawn(Player player, PenaltyProfile.Respawn respawn) {
        if (!player.isOnline()) {
            return;
        }
        if (respawn.setHealth() >= 0) {
            double max = maxHealth(player);
            player.setHealth(Math.min(respawn.setHealth(), max));
        }
        if (respawn.setFood() >= 0) {
            player.setFoodLevel(respawn.setFood());
        }
        for (String raw : respawn.potionEffects()) {
            PotionEffect effect = parsePotion(raw);
            if (effect != null) {
                player.addPotionEffect(effect);
            }
        }
    }

    private static double maxHealth(Player player) {
        var attribute = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        return attribute != null ? attribute.getValue() : 20.0;
    }

    private PotionEffect parsePotion(String raw) {
        try {
            String[] parts = raw.split(":");
            PotionEffectType type = PotionEffectType.getByName(parts[0].trim().toUpperCase(Locale.ROOT));
            if (type == null) {
                plugin.getLogger().warning("Unknown potion effect in config: " + parts[0]);
                return null;
            }
            int duration = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 200;
            int amplifier = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 0;
            return new PotionEffect(type, duration, amplifier);
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("Malformed potion effect in config: " + raw);
            return null;
        }
    }
}
