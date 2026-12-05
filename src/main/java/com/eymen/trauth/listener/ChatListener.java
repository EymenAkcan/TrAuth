package com.eymen.trauth.listener;

import com.eymen.trauth.TrAuthPlugin;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class ChatListener implements Listener {

    private final TrAuthPlugin plugin;

    public ChatListener(TrAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getAuthManager().isPending(player)) {
            return;
        }
        event.setCancelled(true);

        // While a captcha is pending, chat is the answer input.
        if (plugin.getAuthManager().isCaptchaPending(player)) {
            String text = PlainTextComponentSerializer.plainText().serialize(event.message());
            Bukkit.getScheduler().runTask(plugin, () -> plugin.getAuthManager().handleCaptchaAnswer(player, text));
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("[debug] Captcha answer from " + player.getName() + ": " + text);
            }
            return;
        }

        boolean registered = plugin.getStorage().getUser(player.getUniqueId()) != null;
        Bukkit.getScheduler().runTask(plugin, () ->
                player.sendMessage(plugin.getLangManager().msg(
                        registered ? "login-prompt" : "register-prompt",
                        "command", plugin.getLangManager().command(registered ? "login" : "register"))));
    }
}
