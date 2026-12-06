package com.eymen.trauth.command;

import com.eymen.trauth.TrAuthPlugin;
import com.eymen.trauth.config.LangManager;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Registers only the configured language's commands at runtime - plus the
 * full English commands (player and admin) as a second option for every
 * non-English language. There are no short aliases.
 */
public class CommandRegistrar {

    private final TrAuthPlugin plugin;

    public CommandRegistrar(TrAuthPlugin plugin) {
        this.plugin = plugin;
    }

    public void registerCommands() {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();
            LangManager lang = plugin.getLangManager();

            Set<String> registerNames = new LinkedHashSet<>();
            registerNames.add(lang.command("register"));
            Set<String> loginNames = new LinkedHashSet<>();
            loginNames.add(lang.command("login"));
            if (!lang.getLanguageCode().equals("en")) {
                // English is always available as a second option.
                registerNames.add("register");
                loginNames.add("login");
            }
            for (String name : registerNames) {
                registerRegisterCommand(commands, name);
            }
            for (String name : loginNames) {
                registerLoginCommand(commands, name);
            }

            Set<String> adminRoots = new LinkedHashSet<>();
            adminRoots.add(lang.command("admin"));
            if (!lang.getLanguageCode().equals("en")) {
                adminRoots.add("authadmin");
            }
            for (String root : adminRoots) {
                boolean english = root.equals("authadmin") && !lang.command("admin").equals("authadmin");
                registerAdminCommand(commands, root,
                        english ? "unregister" : lang.adminCommand("unregister"),
                        english ? "forcelogin" : lang.adminCommand("forcelogin"),
                        english ? "changepassword" : lang.adminCommand("changepassword"),
                        english ? "reload" : lang.adminCommand("reload"));
            }
        });
    }

    private void registerRegisterCommand(Commands commands, String name) {
        LangManager lang = plugin.getLangManager();
        registerSafe(commands,
                LiteralArgumentBuilder.<CommandSourceStack>literal(name)
                        .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("password", StringArgumentType.word())
                                .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("confirm", StringArgumentType.word())
                                        .executes(ctx -> {
                                            CommandSender sender = ctx.getSource().getSender();
                                            if (sender instanceof Player player) {
                                                plugin.getAuthManager().register(player,
                                                        StringArgumentType.getString(ctx, "password"),
                                                        StringArgumentType.getString(ctx, "confirm"));
                                            } else {
                                                sender.sendMessage(lang.msg("players-only"));
                                            }
                                            return 1;
                                        })))
                        .build(),
                "Register a new account");
    }

    private void registerLoginCommand(Commands commands, String name) {
        LangManager lang = plugin.getLangManager();
        registerSafe(commands,
                LiteralArgumentBuilder.<CommandSourceStack>literal(name)
                        .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("password", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    if (sender instanceof Player player) {
                                        plugin.getAuthManager().login(player,
                                                StringArgumentType.getString(ctx, "password"));
                                    } else {
                                        sender.sendMessage(lang.msg("players-only"));
                                    }
                                    return 1;
                                }))
                        .build(),
                "Login to your account");
    }

    private void registerAdminCommand(Commands commands, String root,
                                      String unregister, String forcelogin,
                                      String changepassword, String reload) {
        LangManager lang = plugin.getLangManager();
        LiteralArgumentBuilder<CommandSourceStack> admin =
                LiteralArgumentBuilder.<CommandSourceStack>literal(root)
                        .requires(source -> source.getSender().hasPermission("trauth.admin"))
                        .executes(ctx -> {
                            CommandSender sender = ctx.getSource().getSender();
                            sender.sendMessage(lang.msg("admin-usage",
                                    "command", root,
                                    "unregister", unregister,
                                    "forcelogin", forcelogin,
                                    "changepassword", changepassword,
                                    "reload", reload));
                            return 1;
                        })
                        .then(LiteralArgumentBuilder.<CommandSourceStack>literal(unregister)
                                .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("player", StringArgumentType.word())
                                        .executes(ctx -> {
                                            plugin.getAuthManager().adminUnregister(ctx.getSource().getSender(),
                                                    StringArgumentType.getString(ctx, "player"));
                                            return 1;
                                        })))
                        .then(LiteralArgumentBuilder.<CommandSourceStack>literal(forcelogin)
                                .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("player", StringArgumentType.word())
                                        .executes(ctx -> {
                                            plugin.getAuthManager().adminForceLogin(ctx.getSource().getSender(),
                                                    StringArgumentType.getString(ctx, "player"));
                                            return 1;
                                        })))
                        .then(LiteralArgumentBuilder.<CommandSourceStack>literal(changepassword)
                                .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("player", StringArgumentType.word())
                                        .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("password", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    plugin.getAuthManager().adminChangePassword(ctx.getSource().getSender(),
                                                            StringArgumentType.getString(ctx, "player"),
                                                            StringArgumentType.getString(ctx, "password"));
                                                    return 1;
                                                }))))
                        .then(LiteralArgumentBuilder.<CommandSourceStack>literal(reload)
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    boolean languageChanged = plugin.reloadAll();
                                    sender.sendMessage(plugin.getLangManager().msg("reload-success"));
                                    if (languageChanged) {
                                        sender.sendMessage(plugin.getLangManager().msg("restart-required"));
                                    }
                                    return 1;
                                }));

        registerSafe(commands, admin.build(), "TrAuth admin command");
    }

    /**
     * One broken command name (e.g. an unsupported non-ASCII literal) must not
     * break the registration of the others.
     */
    private void registerSafe(Commands commands, LiteralCommandNode<CommandSourceStack> node, String description) {
        try {
            commands.register(node, description);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not register command '/" + node.getLiteral()
                    + "': " + e.getMessage() + " - the English command still works.");
        }
    }
}
