package com.eymen.trauth.task;

import com.eymen.trauth.TrAuthPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/** Kicks players who didn't authenticate in time and warns them 10s before. */
public class TimeoutTask {

    private final TrAuthPlugin plugin;
    private BukkitTask task;

    public TimeoutTask(TrAuthPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
    }

    private void tick() {
        long now = System.currentTimeMillis();
        int timeout = plugin.getConfigManager().getTimeoutSeconds();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!plugin.getAuthManager().isPending(player)) {
                continue;
            }
            long elapsed = (now - plugin.getAuthManager().getJoinTime(player)) / 1000L;
            long remaining = timeout - elapsed;
            if (remaining <= 0) {
                plugin.getAuthManager().timeoutKick(player);
            } else if (remaining <= 10 && plugin.getAuthManager().warnOnce(player)) {
                player.sendMessage(plugin.getLangManager().msg("timeout-warning",
                        "seconds", String.valueOf(remaining)));
                plugin.getLangManager().showTitle(player, "title-hurry", "title-hurry-sub",
                        "seconds", String.valueOf(remaining));
            }
        }
    }
}
