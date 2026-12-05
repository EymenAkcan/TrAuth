package com.eymen.trauth.auth;

import com.eymen.trauth.TrAuthPlugin;
import com.eymen.trauth.storage.PendingData;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.UUID;

/**
 * Unauthenticated players wait in an isolated void world on a barrier
 * platform, so their real position (and base) can never be leaked - not
 * even via F3 - and everything is given back after a successful login.
 */
public class AuthRoom {

    public static final String WORLD_NAME = "trauth_auth";
    private static final int PLATFORM_Y = 100;

    private final TrAuthPlugin plugin;
    private World authWorld;

    public AuthRoom(TrAuthPlugin plugin) {
        this.plugin = plugin;
    }

    public void init() {
        this.authWorld = loadOrCreateWorld();
        if (this.authWorld == null) {
            plugin.getLogger().severe("Could not create the auth world '" + WORLD_NAME + "' - falling back to world spawn.");
        }
    }

    public Location getAuthLocation() {
        if (authWorld == null) {
            return null;
        }
        return new Location(authWorld, 0.5, PLATFORM_Y, 0.5, 0f, 0f);
    }

    private World loadOrCreateWorld() {
        World world = Bukkit.getWorld(WORLD_NAME);
        if (world == null) {
            world = new WorldCreator(WORLD_NAME)
                    .generator(new VoidGenerator())
                    .environment(World.Environment.NORMAL)
                    .generateStructures(false)
                    .createWorld();
        }
        if (world == null) {
            return null;
        }

        world.setDifficulty(Difficulty.PEACEFUL);
        world.setAutoSave(false);
        world.setKeepSpawnInMemory(false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_FIRE_TICK, false);
        world.setGameRule(GameRule.FALL_DAMAGE, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, true);
        world.setSpawnLocation(0, PLATFORM_Y, 0);

        // Barrier platform (invisible, solid) - re-applied on every startup.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (world.getBlockAt(dx, PLATFORM_Y - 1, dz).getType() != Material.BARRIER) {
                    world.getBlockAt(dx, PLATFORM_Y - 1, dz).setType(Material.BARRIER);
                }
            }
        }
        return world;
    }

    /** Applied the instant a player joins, before the 1-tick-delayed teleport. */
    public void applyImmediateProtection(Player player) {
        player.setInvulnerable(true);
        if (plugin.getConfigManager().isBlind()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS,
                    Integer.MAX_VALUE, 1, false, false, false));
        }
    }

    public void sendToAuthRoom(Player player) {
        if (!player.isOnline()) {
            return;
        }
        UUID id = player.getUniqueId();

        // Save the real position + inventory once; keep it across crashes/relogs.
        if (plugin.getStorage().getPending(id) == null) {
            Location returnLocation = player.getLocation();
            if (returnLocation.getWorld().getName().equals(WORLD_NAME)) {
                // Pending data was lost while the player was stuck in the auth
                // world - never use the auth world as their "real" position.
                if (!Bukkit.getWorlds().isEmpty()) {
                    returnLocation = Bukkit.getWorlds().get(0).getSpawnLocation();
                }
            }
            plugin.getStorage().savePending(id, PendingData.fromPlayer(player, returnLocation));
        }

        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.getInventory().setItemInOffHand(null);
        player.setLevel(0);
        player.setExp(0f);
        player.setTotalExperience(0);

        Location target = getAuthLocation();
        if (target == null) {
            target = player.getWorld().getSpawnLocation();
        }
        player.setInvulnerable(true);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.teleport(target);
        player.setFallDistance(0f);
        hideFromTabList(player);

        if (plugin.getConfigManager().isBlind()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS,
                    Integer.MAX_VALUE, 1, false, false, false));
        }
        if (plugin.getConfigManager().isHidePlayers()) {
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (other.equals(player)) {
                    continue;
                }
                other.hidePlayer(plugin, player);
                player.hidePlayer(plugin, other);
            }
        }
    }

    public void returnToGame(Player player) {
        if (!player.isOnline()) {
            return;
        }
        UUID id = player.getUniqueId();
        PendingData data = plugin.getStorage().getPending(id);

        player.removePotionEffect(PotionEffectType.BLINDNESS);
        player.setInvulnerable(false);

        if (data != null) {
            Location location = data.toLocation();
            if (location != null) {
                player.teleport(location);
            } else {
                plugin.getLogger().warning("Could not restore location of " + player.getName()
                        + ": world not found. Inventory was restored.");
            }
            data.restore(player);
            player.setNoDamageTicks(20);
            player.setFallDistance(0f);
        } else {
            player.setAllowFlight(false);
            player.setFlying(false);
        }

        for (Player other : Bukkit.getOnlinePlayers()) {
            other.showPlayer(plugin, player);
            player.showPlayer(plugin, other);
        }
        showInTabList(player);
    }

    /** Best-effort tab hiding - the Paper API cannot fully remove a tab entry. */
    private void hideFromTabList(Player player) {
        try {
            player.setPlayerListName("");
        } catch (Exception ignored) {
            // duplicate or blank names can be rejected - not critical
        }
    }

    private void showInTabList(Player player) {
        try {
            player.setPlayerListName(null);
        } catch (Exception ignored) {
            // not critical
        }
    }
}
