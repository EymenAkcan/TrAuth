package com.eymen.trauth.storage;

import com.eymen.trauth.TrAuthPlugin;
import com.eymen.trauth.model.UserRecord;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class YamlStorage {

    private final TrAuthPlugin plugin;
    private final File usersFile;
    private final File pendingFile;
    private final Map<UUID, UserRecord> users = new ConcurrentHashMap<>();
    private final Map<UUID, PendingData> pending = new ConcurrentHashMap<>();
    private final Object lock = new Object();

    public YamlStorage(TrAuthPlugin plugin) {
        this.plugin = plugin;
        this.usersFile = new File(plugin.getDataFolder(), "users.yml");
        this.pendingFile = new File(plugin.getDataFolder(), "pending-data.yml");
    }

    public void load() {
        backupUsersFile();
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(usersFile);
        for (String key : cfg.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                users.put(uuid, new UserRecord(
                        uuid,
                        cfg.getString(key + ".name", "unknown"),
                        cfg.getString(key + ".password-hash", ""),
                        cfg.getLong(key + ".registered-at"),
                        cfg.getLong(key + ".last-login"),
                        cfg.getString(key + ".last-ip", "")));
                users.get(uuid).setLockedUntil(cfg.getLong(key + ".locked-until"));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Skipping invalid user entry: " + key);
            }
        }

        YamlConfiguration pcfg = YamlConfiguration.loadConfiguration(pendingFile);
        for (String key : pcfg.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                PendingData data = PendingData.deserialize(pcfg.getConfigurationSection(key));
                if (data != null) {
                    pending.put(uuid, data);
                }
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Skipping invalid pending entry: " + key);
            }
        }
    }

    public void save() {
        synchronized (lock) {
            YamlConfiguration cfg = new YamlConfiguration();
            for (UserRecord user : users.values()) {
                String path = user.getUuid().toString();
                cfg.set(path + ".name", user.getName());
                cfg.set(path + ".password-hash", user.getPasswordHash());
                cfg.set(path + ".registered-at", user.getRegisteredAt());
                cfg.set(path + ".last-login", user.getLastLogin());
                cfg.set(path + ".last-ip", user.getLastIp());
                cfg.set(path + ".locked-until", user.getLockedUntil());
            }
            saveAtomic(cfg, usersFile);

            YamlConfiguration pcfg = new YamlConfiguration();
            for (Map.Entry<UUID, PendingData> entry : pending.entrySet()) {
                ConfigurationSection section = pcfg.createSection(entry.getKey().toString());
                entry.getValue().serialize(section);
            }
            saveAtomic(pcfg, pendingFile);
        }
    }

    private void saveAtomic(YamlConfiguration cfg, File target) {
        try {
            File temp = new File(target.getParentFile(), target.getName() + ".tmp");
            cfg.save(temp);
            try {
                Files.move(temp.toPath(), target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception atomicFailed) {
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Could not save " + target.getName() + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Users
    // ------------------------------------------------------------------

    public UserRecord getUser(UUID uuid) {
        return users.get(uuid);
    }

    public UserRecord getUserByName(String name) {
        for (UserRecord user : users.values()) {
            if (user.getName().equalsIgnoreCase(name)) {
                return user;
            }
        }
        return null;
    }

    public void createUser(UserRecord user) {
        users.put(user.getUuid(), user);
        save();
    }

    public void deleteUser(UUID uuid) {
        users.remove(uuid);
        save();
    }

    public void updateLogin(UUID uuid, String ip, long time) {
        UserRecord user = users.get(uuid);
        if (user != null) {
            user.setLastIp(ip);
            user.setLastLogin(time);
            save();
        }
    }

    public void updatePassword(UUID uuid, String hash) {
        UserRecord user = users.get(uuid);
        if (user != null) {
            user.setPasswordHash(hash);
            save();
        }
    }

    public void updateLock(UUID uuid, long lockedUntil) {
        UserRecord user = users.get(uuid);
        if (user != null && user.getLockedUntil() != lockedUntil) {
            user.setLockedUntil(lockedUntil);
            save();
        }
    }

    public int countAccountsOnIp(String ip, UUID exclude) {
        int count = 0;
        for (UserRecord user : users.values()) {
            if (user.getUuid().equals(exclude)) {
                continue;
            }
            if (ip.equals(user.getLastIp())) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------
    // Pending (unauthenticated) player data
    // ------------------------------------------------------------------

    public PendingData getPending(UUID uuid) {
        return pending.get(uuid);
    }

    public void savePending(UUID uuid, PendingData data) {
        pending.put(uuid, data);
        save();
    }

    public void clearPending(UUID uuid) {
        if (pending.remove(uuid) != null) {
            save();
        }
    }

    /** Keeps the last 5 snapshots of users.yml in plugins/TrAuth/backups/. */
    private void backupUsersFile() {
        if (!usersFile.exists() || usersFile.length() == 0) {
            return;
        }
        File backupDir = new File(plugin.getDataFolder(), "backups");
        if (!backupDir.exists() && !backupDir.mkdirs()) {
            return;
        }
        String stamp = new java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new java.util.Date());
        File backup = new File(backupDir, "users-" + stamp + ".yml");
        try {
            java.nio.file.Files.copy(usersFile.toPath(), backup.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not back up users.yml: " + e.getMessage());
            return;
        }
        File[] files = backupDir.listFiles((dir, name) -> name.startsWith("users-") && name.endsWith(".yml"));
        if (files != null && files.length > 5) {
            java.util.Arrays.sort(files, java.util.Comparator.comparingLong(File::lastModified));
            for (int i = 0; i < files.length - 5; i++) {
                files[i].delete();
            }
        }
    }
}
