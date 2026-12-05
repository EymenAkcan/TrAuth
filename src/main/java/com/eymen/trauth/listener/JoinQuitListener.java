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
            event.joinMessage(null);
        }

        if (Bukkit.getOnlineMode() && player.hasPermission("trauth.admin")) {
            player.sendMessage(plugin.getLangManager().msg("premium-warning"));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        if (plugin.getAuthManager().isPending(event.getPlayer())) {
            event.quitMessage(null);
        }
        plugin.getAuthManager().handleQuit(event.getPlayer());
    }
}
