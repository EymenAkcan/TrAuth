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

        if (!player.isOnline() || plugin.getAuthManager().isPending(player)) {
            // Kicked during auth, or still authenticating: the [+] message is
            // sent from AuthManager.authenticate() after a successful login,
            // never from inside the auth void world.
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
        if (plugin.getAuthManager().isPending(event.getPlayer())) {
            // Never authenticated - they were never really "in".
            event.quitMessage(null);
        } else {
            event.quitMessage(plugin.getLangManager().msg("quit-message", "player", event.getPlayer().getName()));
        }
        plugin.getAuthManager().handleQuit(event.getPlayer());
    }
}
