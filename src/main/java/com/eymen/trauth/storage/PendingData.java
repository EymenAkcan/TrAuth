package com.eymen.trauth.storage;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Everything that is temporarily taken from a player while they are
 * unauthenticated: their position, inventory (main + armor + offhand),
 * XP and flight state. Persisted to disk so a server crash can never
 * eat items.
 */
public class PendingData {

    private final String world;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final List<String> items;
    private final List<String> armor;
    private final String offhand;
    private final int xpLevel;
    private final float xpExp;
    private final int totalXp;
    private final boolean allowFlight;

    public PendingData(String world, double x, double y, double z, float yaw, float pitch,
                       List<String> items, List<String> armor, String offhand,
                       int xpLevel, float xpExp, int totalXp, boolean allowFlight) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.items = items;
        this.armor = armor;
        this.offhand = offhand;
        this.xpLevel = xpLevel;
        this.xpExp = xpExp;
        this.totalXp = totalXp;
        this.allowFlight = allowFlight;
    }

    public static PendingData fromPlayer(Player player) {
        return fromPlayer(player, player.getLocation());
    }

    public static PendingData fromPlayer(Player player, Location location) {
        List<String> armor = encodeAll(player.getInventory().getArmorContents());
        ItemStack offhandItem = player.getInventory().getItemInOffHand();
        return new PendingData(
                location.getWorld().getName(),
                location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch(),
                encodeAll(player.getInventory().getContents()),
                armor,
                isEmpty(offhandItem) ? "" : encode(offhandItem),
                player.getLevel(), player.getExp(), player.getTotalExperience(),
                player.getAllowFlight());
    }

    public Location toLocation() {
        World w = Bukkit.getWorld(world);
        if (w == null) {
            return null;
        }
        return new Location(w, x, y, z, yaw, pitch);
    }

    public void restore(Player player) {
        player.getInventory().setContents(decodeAll(items));
        // Applied explicitly as well - never trust a single source for items.
        if (!armor.isEmpty()) {
            player.getInventory().setArmorContents(decodeAll(armor));
        }
        if (!offhand.isEmpty()) {
            player.getInventory().setItemInOffHand(decode(offhand));
        }
        player.setLevel(xpLevel);
        player.setExp(xpExp);
        player.setTotalExperience(totalXp);
        player.setAllowFlight(allowFlight);
        if (!allowFlight) {
            player.setFlying(false);
        }
    }

    private static List<String> encodeAll(ItemStack[] contents) {
        List<String> result = new ArrayList<>();
        if (contents == null) {
            return result;
        }
        for (ItemStack item : contents) {
            result.add(isEmpty(item) ? "" : encode(item));
        }
        return result;
    }

    /** Empty slots can be null OR AIR - serializing an empty item throws. */
    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    private static ItemStack[] decodeAll(List<String> data) {
        ItemStack[] result = new ItemStack[data.size()];
        for (int i = 0; i < data.size(); i++) {
            String entry = data.get(i);
            result[i] = entry.isEmpty() ? null : decode(entry);
        }
        return result;
    }

    private static String encode(ItemStack item) {
        return Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    private static ItemStack decode(String data) {
        return ItemStack.deserializeBytes(Base64.getDecoder().decode(data));
    }

    public void serialize(ConfigurationSection section) {
        section.set("world", world);
        section.set("x", x);
        section.set("y", y);
        section.set("z", z);
        section.set("yaw", yaw);
        section.set("pitch", pitch);
        section.set("items", items);
        section.set("armor", armor);
        section.set("offhand", offhand);
        section.set("xp-level", xpLevel);
        section.set("xp-exp", xpExp);
        section.set("xp-total", totalXp);
        section.set("allow-flight", allowFlight);
    }

    public static PendingData deserialize(ConfigurationSection section) {
        if (section == null || !section.isSet("world")) {
            return null;
        }
        return new PendingData(
                section.getString("world", "world"),
                section.getDouble("x"),
                section.getDouble("y"),
                section.getDouble("z"),
                (float) section.getDouble("yaw"),
                (float) section.getDouble("pitch"),
                section.getStringList("items"),
                section.getStringList("armor"),
                section.getString("offhand", ""),
                section.getInt("xp-level"),
                (float) section.getDouble("xp-exp"),
                section.getInt("xp-total"),
                section.getBoolean("allow-flight"));
    }
}
