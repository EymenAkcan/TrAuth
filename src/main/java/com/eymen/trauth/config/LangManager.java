package com.eymen.trauth.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class LangManager {

    private static final String ASCII_COMMAND = "[A-Za-z0-9_-]+";
    private static final Map<String, String> ENGLISH_COMMANDS = Map.of(
            "register", "register",
            "login", "login",
            "admin", "authadmin",
            "admin-unregister", "unregister",
            "admin-forcelogin", "forcelogin",
            "admin-changepassword", "changepassword");
    private static final Title.Times TITLE_TIMES = Title.Times.times(
            Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofSeconds(1));

    private record SoundPlay(org.bukkit.Sound sound, float volume, float pitch) { }

    private static final Map<String, SoundPlay> TITLE_SOUNDS = Map.ofEntries(
            // success - bright level-up chime
            Map.entry("title-registered", new SoundPlay(org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f)),
            Map.entry("title-logged-in", new SoundPlay(org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f)),
            // errors - villager "no", slightly different tones
            Map.entry("title-wrong-password", new SoundPlay(org.bukkit.Sound.ENTITY_VILLAGER_NO, 1f, 1f)),
            Map.entry("title-weak-password", new SoundPlay(org.bukkit.Sound.ENTITY_VILLAGER_NO, 1f, 1.4f)),
            Map.entry("title-passwords-dont-match", new SoundPlay(org.bukkit.Sound.ENTITY_VILLAGER_NO, 1f, 1.4f)),
            // locked - low ominous bass
            Map.entry("title-locked", new SoundPlay(org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.5f)),
            // captcha - attention ping
            Map.entry("title-captcha", new SoundPlay(org.bukkit.Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.2f)),
            // hurry - bass + a second lower note 5 ticks later
            Map.entry("title-hurry", new SoundPlay(org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 1f)),
            // movement reminder - soft click, not annoying every 5s
            Map.entry("title-register", new SoundPlay(org.bukkit.Sound.UI_BUTTON_CLICK, 0.7f, 1.2f)),
            Map.entry("title-login", new SoundPlay(org.bukkit.Sound.UI_BUTTON_CLICK, 0.7f, 1f)));

    private final JavaPlugin plugin;
    private final YamlConfiguration lang;
    private final YamlConfiguration defaults;
    private final String languageCode;
    private final MiniMessage mini = MiniMessage.miniMessage();
    private final Set<String> warnedCommands = ConcurrentHashMap.newKeySet();

    public LangManager(JavaPlugin plugin, String code) {
        this.plugin = plugin;
        File folder = new File(plugin.getDataFolder(), "lang");
        File file = new File(folder, code + ".yml");

        if (!file.exists()) {
            try {
                plugin.saveResource("lang/" + code + ".yml", false);
            } catch (IllegalArgumentException ignored) {
                // language file is not bundled in the jar
            }
        }
        if (!file.exists()) {
            plugin.saveResource("lang/en.yml", false);
            file = new File(folder, "en.yml");
            if (!code.equals("en")) {
                plugin.getLogger().warning("Language file '" + code + ".yml' not found, falling back to en.");
            }
            code = "en";
        }
        this.languageCode = code;
        this.defaults = loadBundled(code);
        upgradeIfOutdated(file, code);

        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            this.lang = YamlConfiguration.loadConfiguration(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load language file " + file, e);
        }
        mergeMissing(file);
    }

    private YamlConfiguration loadBundled(String code) {
        try (InputStream in = plugin.getResource("lang/" + code + ".yml")) {
            if (in == null) {
                return new YamlConfiguration();
            }
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return new YamlConfiguration();
        }
    }

    /**
     * Replaces the local file with the bundled one when the bundled file is
     * newer (lang-version). The old file is kept as <name>.old.
     */
    private void upgradeIfOutdated(File file, String code) {
        int bundledVersion = defaults.getInt("lang-version", 1);
        try {
            YamlConfiguration existing;
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                existing = YamlConfiguration.loadConfiguration(reader);
            }
            if (existing.getInt("lang-version", 1) < bundledVersion) {
                Files.copy(file.toPath(), new File(file.getPath() + ".old").toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
                try (InputStream fresh = plugin.getResource("lang/" + code + ".yml")) {
                    if (fresh != null) {
                        Files.copy(fresh, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                plugin.getLogger().info("Updated language file " + file.getName() + " to version "
                        + bundledVersion + " (old file kept as " + file.getName() + ".old).");
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Could not update language file " + file.getName() + ": " + e.getMessage());
        }
    }

    /** Adds any message that exists in the bundled file but not in the local one. */
    private void mergeMissing(File file) {
        boolean changed = false;
        for (String key : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(key)) {
                continue;
            }
            if (!lang.isSet(key)) {
                lang.set(key, defaults.get(key));
                changed = true;
            }
        }
        if (changed) {
            try {
                lang.save(file);
                plugin.getLogger().info("Added missing messages to " + file.getName() + ".");
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save merged language file: " + e.getMessage());
            }
        }
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public String raw(String key) {
        String value = lang.getString("messages." + key);
        if (value == null) {
            value = defaults.getString("messages." + key);
        }
        return value == null ? "<red>[TrAuth] Missing message: " + key + "</red>" : value;
    }

    public Component msg(String key, String... placeholders) {
        String text = raw(key);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("{" + placeholders[i] + "}", placeholders[i + 1]);
        }
        return mini.deserialize(text);
    }

    /** Strips MiniMessage tags - useful for console log messages. */
    public String plain(String key) {
        return raw(key).replaceAll("<[^>]+>", "");
    }

    public String command(String key) {
        String configured = lang.getString("commands." + key);
        if (configured == null) {
            configured = defaults.getString("commands." + key);
        }
        return safeCommand(configured, ENGLISH_COMMANDS.getOrDefault(key, key), key);
    }

    public String adminCommand(String key) {
        String configured = lang.getString("admin-commands." + key);
        if (configured == null) {
            configured = defaults.getString("admin-commands." + key);
        }
        return safeCommand(configured, ENGLISH_COMMANDS.getOrDefault("admin-" + key, key), "admin-" + key);
    }

    /**
     * Minecraft command names must be ASCII to be typeable everywhere.
     * Non-ASCII names (e.g. Cyrillic) are allowed but a warning is printed -
     * the English name is always registered as a second option anyway.
     */
    private String safeCommand(String configured, String fallback, String key) {
        if (configured == null || configured.isBlank() || configured.contains(" ")) {
            if (warnedCommands.add(key)) {
                plugin.getLogger().warning("Command name for '" + key
                        + "' is missing, using English '" + fallback + "'.");
            }
            return fallback;
        }
        if (!configured.matches(ASCII_COMMAND) && warnedCommands.add(key)) {
            plugin.getLogger().warning("Command name '" + configured + "' for '" + key
                    + "' contains non-ASCII characters - it may not be typeable on every client. '"
                    + fallback + "' is registered as a second option.");
        }
        return configured;
    }

    public void showTitle(Player player, String titleKey, String subtitleKey, String... placeholders) {
        if (!plugin.getConfig().getBoolean("titles.enabled", true)) {
            return;
        }
        Component title = msg(titleKey, placeholders);
        Component subtitle = msg(subtitleKey, placeholders);
        player.showTitle(Title.title(title, subtitle, TITLE_TIMES));
        var sound = TITLE_SOUNDS.get(titleKey);
        if (sound != null && plugin.getConfig().getBoolean("sounds.enabled", true)) {
            player.playSound(player.getLocation(), sound.sound(), sound.volume(), sound.pitch());
            if (titleKey.equals("title-hurry")) {
                plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.7f), 5L);
            }
        }
    }
}
