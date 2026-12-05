package com.eymen.trauth.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class ConfigManager {

    private final JavaPlugin plugin;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration config() {
        return plugin.getConfig();
    }

    public String getLanguage() {
        return config().getString("language", "en");
    }

    public int getTimeoutSeconds() {
        return config().getInt("timeout-seconds", 60);
    }

    public int getMaxLoginAttempts() {
        return config().getInt("max-login-attempts", 3);
    }

    public int getLockoutSeconds() {
        return config().getInt("lockout-seconds", 300);
    }

    public int getMinPasswordLength() {
        return config().getInt("password.min-length", 6);
    }

    public int getMaxPasswordLength() {
        return config().getInt("password.max-length", 64);
    }

    public boolean isSessionEnabled() {
        return config().getBoolean("session.enabled", false);
    }

    public int getSessionTimeoutMinutes() {
        return config().getInt("session.timeout-minutes", 30);
    }

    public boolean isSessionRequireSameIp() {
        return config().getBoolean("session.require-same-ip", true);
    }

    public int getMaxAccountsPerIp() {
        return config().getInt("max-accounts-per-ip", 1);
    }

    public int getMaxJoinsPerIp() {
        return config().getInt("anti-bot.max-joins-per-ip", 3);
    }

    public int getAntiBotWindowSeconds() {
        return config().getInt("anti-bot.window-seconds", 10);
    }

    public boolean isCaptchaEnabled() {
        return config().getBoolean("captcha.enabled", true);
    }

    public int getCaptchaMaxAttempts() {
        return config().getInt("captcha.max-attempts", 3);
    }

    public int getPromptRepeatSeconds() {
        return config().getInt("prompt.repeat-seconds", 5);
    }

    public boolean isTitlesEnabled() {
        return config().getBoolean("titles.enabled", true);
    }

    public boolean isDisableOnPremium() {
        return config().getBoolean("premium.disable-on-premium", false);
    }

    public boolean isBlind() {
        return config().getBoolean("restrictions.blind", true);
    }

    public boolean isHidePlayers() {
        return config().getBoolean("restrictions.hide-players", true);
    }
}
