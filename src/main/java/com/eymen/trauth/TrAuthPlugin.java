package com.eymen.trauth;

import com.eymen.trauth.auth.AuthManager;
import com.eymen.trauth.auth.AuthRoom;
import com.eymen.trauth.command.CommandRegistrar;
import com.eymen.trauth.config.ConfigManager;
import com.eymen.trauth.config.LangManager;
import com.eymen.trauth.listener.ChatListener;
import com.eymen.trauth.listener.JoinQuitListener;
import com.eymen.trauth.listener.RestrictionListener;
import com.eymen.trauth.security.PasswordHasher;
import com.eymen.trauth.storage.YamlStorage;
import com.eymen.trauth.task.TimeoutTask;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class TrAuthPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private LangManager langManager;
    private YamlStorage storage;
    private PasswordHasher passwordHasher;
    private AuthRoom authRoom;
    private AuthManager authManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.configManager = new ConfigManager(this);
        this.langManager = new LangManager(this, configManager.getLanguage());
        this.storage = new YamlStorage(this);
        this.storage.load();
        this.passwordHasher = new PasswordHasher();
        this.authRoom = new AuthRoom(this);
        this.authRoom.init();
        this.authManager = new AuthManager(this);

        Bukkit.getPluginManager().registerEvents(new JoinQuitListener(this), this);
        Bukkit.getPluginManager().registerEvents(new RestrictionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ChatListener(this), this);

        new CommandRegistrar(this).registerCommands();
        new TimeoutTask(this).start();

        if (Bukkit.getOnlineMode()) {
            getLogger().warning(langManager.plain("premium-warning"));
            if (configManager.isDisableOnPremium()) {
                getLogger().warning("TrAuth disabled: server is running in online-mode.");
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
        }

        if (Bukkit.getPluginManager().getPlugin("AuthMe") != null) {
            getLogger().warning(langManager.plain("command-conflict"));
        }

        int bstatsId = getConfig().getInt("bstats.plugin-id", 35900);
        if (bstatsId > 0) {
            org.bstats.bukkit.Metrics metrics = new org.bstats.bukkit.Metrics(this, bstatsId);
            metrics.addCustomChart(new org.bstats.charts.SimplePie("language",
                    () -> langManager.getLanguageCode()));
            getLogger().info("bStats enabled (plugin id " + bstatsId + ").");
        }
        getLogger().info("TrAuth enabled (language: " + langManager.getLanguageCode() + ").");
        getLogger().info("Captcha: " + (configManager.isCaptchaEnabled() ? "on" : "off")
                + " | Session: " + (configManager.isSessionEnabled() ? "on" : "off")
                + " | Max accounts/IP: " + configManager.getMaxAccountsPerIp()
                + " | Debug: " + (getConfig().getBoolean("debug", false) ? "on" : "off"));
    }

    @Override
    public void onDisable() {
        if (storage != null) {
            storage.save();
        }
    }

    /** @return true if the language changed (command names need a restart to change). */
    public boolean reloadAll() {
        String oldLanguage = langManager.getLanguageCode();
        reloadConfig();
        this.langManager = new LangManager(this, configManager.getLanguage());
        getLogger().info("Configuration and language files reloaded.");
        return !langManager.getLanguageCode().equals(oldLanguage);
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LangManager getLangManager() {
        return langManager;
    }

    public YamlStorage getStorage() {
        return storage;
    }

    public PasswordHasher getPasswordHasher() {
        return passwordHasher;
    }

    public AuthRoom getAuthRoom() {
        return authRoom;
    }

    public AuthManager getAuthManager() {
        return authManager;
    }
}
