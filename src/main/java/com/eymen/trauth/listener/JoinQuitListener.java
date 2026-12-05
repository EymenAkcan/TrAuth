package com.eymen.trauth.listener;

import com.eymen.trauth.TrAuthPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class JoinQuitListener implements Listener {

    private final TrAuthPlugin plugin;

    public JoinQuitListener(TrAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getAuthManager().handleJoin(player);

        if (!player.isOnline()) {
            // Kicked during auth (IP limit / anti-bot) - don't announce a join.
            event.joinMessage(null);
        } else {
            event.joinMessage(plugin.getLangManager().msg("join-message", "player", player.getName()));
        }

        if (Bukkit.getOnlineMode() && player.hasPermission("trauth.admin")) {
            player.sendMessage(plugin.getLangManager().msg("premium-warning"));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        event.quitMessage(plugin.getLangManager().msg("quit-message", "player", event.getPlayer().getName()));
        plugin.getAuthManager().handleQuit(event.getPlayer());
    }
}
