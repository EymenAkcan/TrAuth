package com.eymen.trauth.auth;

import com.eymen.trauth.TrAuthPlugin;
import com.eymen.trauth.config.LangManager;
import com.eymen.trauth.model.UserRecord;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AuthManager {

    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "123456", "password", "qwerty", "123456789", "12345678", "12345", "111111",
            "1234567", "123123", "abc123", "minecraft", "iloveyou", "654321", "letmein",
            "admin", "welcome", "monkey", "dragon", "master", "shadow", "qwerty123",
            "000000", "1q2w3e", "login", "register", "kayit", "giris", "sifre", "şifre",
            "parola", "1234567890", "пароль", "contraseña", "password1");

    private final TrAuthPlugin plugin;
    private final Map<UUID, AuthState> states = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> attempts = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lockUntil = new ConcurrentHashMap<>();
    private final Map<UUID, Long> joinTime = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastPrompt = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> captchaAnswers = new ConcurrentHashMap<>();
    private final Map<UUID, String> captchaQuestions = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> captchaAttempts = new ConcurrentHashMap<>();
    private final Map<String, Deque<Long>> joinAttempts = new ConcurrentHashMap<>();
    private final Set<UUID> warned = ConcurrentHashMap.newKeySet();
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();
    private final Random random = new Random();

    public AuthManager(TrAuthPlugin plugin) {
        this.plugin = plugin;
    }

    private LangManager lang() {
        return plugin.getLangManager();
    }

    private void debug(String message) {
        if (plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("[debug] " + message);
        }
    }

    public static String getIp(Player player) {
        if (player.getAddress() == null || player.getAddress().getAddress() == null) {
            return "unknown";
        }
        return player.getAddress().getAddress().getHostAddress();
    }

    public boolean isPending(Player player) {
        return states.containsKey(player.getUniqueId());
    }

    public long getJoinTime(Player player) {
        return joinTime.getOrDefault(player.getUniqueId(), System.currentTimeMillis());
    }

    /** @return true the first time it is called for this player (used for the timeout warning). */
    public boolean warnOnce(Player player) {
        return warned.add(player.getUniqueId());
    }

    // ------------------------------------------------------------------
    // Prompts (chat + big title)
    // ------------------------------------------------------------------

    public void sendPrompt(Player player) {
        boolean registered = plugin.getStorage().getUser(player.getUniqueId()) != null;
        String command = lang().command(registered ? "login" : "register");
        player.sendMessage(lang().msg(registered ? "login-prompt" : "register-prompt",
                "command", command, "second", secondCommand(command, registered)));
        showPromptTitle(player, registered, command);
    }

    /** Same prompt, but throttled - used when a pending player tries to move. */
    public void sendMovePrompt(Player player) {
        if (!throttle(player.getUniqueId())) {
            return;
        }
        if (isCaptchaPending(player)) {
            remindCaptcha(player);
            return;
        }
        boolean registered = plugin.getStorage().getUser(player.getUniqueId()) != null;
        String command = lang().command(registered ? "login" : "register");
        player.sendMessage(lang().msg("prompt-blocked",
                "command", command, "second", secondCommand(command, registered)));
        showPromptTitle(player, registered, command);
    }

    private boolean throttle(UUID id) {
        int seconds = plugin.getConfigManager().getPromptRepeatSeconds();
        if (seconds <= 0) {
            return false;
        }
        long now = System.currentTimeMillis();
        Long last = lastPrompt.get(id);
        if (last != null && now - last < seconds * 1000L) {
            return false;
        }
        lastPrompt.put(id, now);
        return true;
    }

    private boolean isLocked(UUID id) {
        Long lock = lockUntil.get(id);
        return lock != null && lock > System.currentTimeMillis();
    }

    private void showPromptTitle(Player player, boolean registered, String command) {
        String second = secondCommand(command, registered);
        if (registered) {
            lang().showTitle(player, "title-login", "title-login-sub", "command", command, "second", second);
        } else {
            lang().showTitle(player, "title-register", "title-register-sub", "command", command, "second", second);
        }
    }

    /** English command hint, shown as a second option for non-English languages. */
    private String secondCommand(String command, boolean registered) {
        String english = registered ? "login" : "register";
        return command.equalsIgnoreCase(english)
                ? ""
                : " <dark_gray>|</dark_gray> <yellow>/" + english + "</yellow>";
    }

    // ------------------------------------------------------------------
    // Captcha
    // ------------------------------------------------------------------

    public boolean isCaptchaPending(Player player) {
        return captchaAnswers.containsKey(player.getUniqueId());
    }

    private void sendInitialPrompt(Player player) {
        // Captcha only for new registrations - registered players go straight to login.
        boolean registered = plugin.getStorage().getUser(player.getUniqueId()) != null;
        if (!registered
                && plugin.getConfigManager().isCaptchaEnabled()
                && !player.hasPermission("trauth.bypass-captcha")) {
            sendCaptcha(player);
        } else {
            sendPrompt(player);
        }
    }

    private void sendCaptcha(Player player) {
        int answer;
        String question;
        switch (random.nextInt(4)) {
            case 0 -> {
                int a = 2 + random.nextInt(8);
                int b = 1 + random.nextInt(9);
                answer = a + b;
                question = a + " + " + b;
            }
            case 1 -> {
                int a = 2 + random.nextInt(8);
                int b = 1 + random.nextInt(9);
                int big = Math.max(a, b);
                int small = Math.min(a, b);
                answer = big - small;
                question = big + " - " + small;
            }
            case 2 -> {
                int a = 2 + random.nextInt(8);
                int b = 2 + random.nextInt(8);
                answer = a * b;
                question = a + " × " + b;
            }
            default -> {
                // Exact division with a single-digit dividend: (q*d) / d = q
                int divisor = 2 + random.nextInt(8);
                int quotient = 1 + random.nextInt(9 / divisor);
                answer = quotient;
                question = (quotient * divisor) + " ÷ " + divisor;
            }
        }
        captchaAnswers.put(player.getUniqueId(), answer);
        captchaQuestions.put(player.getUniqueId(), question);
        debug("Captcha for " + player.getName() + ": " + question + " = " + answer);
        player.sendMessage(lang().msg("captcha-prompt", "question", question));
        lang().showTitle(player, "title-captcha", "title-captcha-sub", "question", question);
    }

    public void remindCaptcha(Player player) {
        String question = captchaQuestions.get(player.getUniqueId());
        if (question == null) {
            sendCaptcha(player);
            return;
        }
        player.sendMessage(lang().msg("captcha-prompt", "question", question));
        lang().showTitle(player, "title-captcha", "title-captcha-sub", "question", question);
    }

    public void handleCaptchaAnswer(Player player, String input) {
        Integer expected = captchaAnswers.get(player.getUniqueId());
        if (expected == null) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            value = Integer.MIN_VALUE;
        }
        if (value == expected) {
            captchaAnswers.remove(player.getUniqueId());
            captchaQuestions.remove(player.getUniqueId());
            captchaAttempts.remove(player.getUniqueId());
            player.sendMessage(lang().msg("captcha-success"));
            sendPrompt(player);
            return;
        }
        int used = captchaAttempts.merge(player.getUniqueId(), 1, Integer::sum);
        int max = plugin.getConfigManager().getCaptchaMaxAttempts();
        if (used >= max) {
            captchaAnswers.remove(player.getUniqueId());
            captchaQuestions.remove(player.getUniqueId());
            captchaAttempts.remove(player.getUniqueId());
            kick(player, "kick-captcha");
        } else {
            player.sendMessage(lang().msg("captcha-wrong", "attempts", String.valueOf(max - used)));
            sendCaptcha(player);
        }
    }

    // ------------------------------------------------------------------
    // Join / quit
    // ------------------------------------------------------------------

    public void handleJoin(Player player) {
        UUID id = player.getUniqueId();
        joinTime.put(id, System.currentTimeMillis());
        String ip = getIp(player);

        if (!player.hasPermission("trauth.bypass-anti-bot") && isJoinRateLimited(ip)) {
            kick(player, "kick-anti-bot");
            return;
        }

        int maxAccounts = plugin.getConfigManager().getMaxAccountsPerIp();
        if (maxAccounts > 0 && !player.hasPermission("trauth.bypass-ip-limit")
                && plugin.getStorage().countAccountsOnIp(ip, id) >= maxAccounts) {
            kick(player, "kick-ip-limit");
            return;
        }

        UserRecord user = plugin.getStorage().getUser(id);

        if (user == null) {
            states.put(id, AuthState.PENDING_REGISTER);
            plugin.getAuthRoom().applyImmediateProtection(player);
            sendInitialPrompt(player);
            scheduleAuthRoom(player);
            return;
        }

        // Restore a persisted lockout across restarts and show it immediately.
        if (user.getLockedUntil() > System.currentTimeMillis()) {
            lockUntil.put(id, user.getLockedUntil());
            long minutes = Math.max(1, (user.getLockedUntil() - System.currentTimeMillis()) / 60_000);
            player.sendMessage(lang().msg("locked-out", "minutes", String.valueOf(minutes)));
            lang().showTitle(player, "title-locked", "title-locked-sub", "minutes", String.valueOf(minutes));
        }

        if (!isLocked(id) && isSessionValid(user, ip)) {
            player.sendMessage(lang().msg("session-restored"));
            lang().showTitle(player, "title-logged-in", "title-logged-in-sub");
            plugin.getStorage().updateLogin(id, ip, System.currentTimeMillis());
            plugin.getAuthRoom().returnToGame(player);
            plugin.getStorage().clearPending(id);
            return;
        }

        states.put(id, AuthState.PENDING_LOGIN);
        plugin.getAuthRoom().applyImmediateProtection(player);
        sendInitialPrompt(player);
        scheduleAuthRoom(player);
    }

    public void handleQuit(Player player) {
        UUID id = player.getUniqueId();
        states.remove(id);
        joinTime.remove(id);
        warned.remove(id);
        lastPrompt.remove(id);
        busy.remove(id);
        captchaAnswers.remove(id);
        captchaQuestions.remove(id);
        captchaAttempts.remove(id);
    }

    private void scheduleAuthRoom(Player player) {
        // 1 tick later so spawn/teleport plugins don't override the auth room.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && isPending(player)) {
                plugin.getAuthRoom().sendToAuthRoom(player);
            }
        });
    }

    private boolean isSessionValid(UserRecord user, String ip) {
        if (!plugin.getConfigManager().isSessionEnabled()) {
            return false;
        }
        if (plugin.getConfigManager().isSessionRequireSameIp()
                && (user.getLastIp() == null || !user.getLastIp().equals(ip))) {
            return false;
        }
        long timeout = plugin.getConfigManager().getSessionTimeoutMinutes() * 60_000L;
        return System.currentTimeMillis() - user.getLastLogin() <= timeout;
    }

    private boolean isJoinRateLimited(String ip) {
        int max = plugin.getConfigManager().getMaxJoinsPerIp();
        if (max <= 0) {
            return false;
        }
        long now = System.currentTimeMillis();
        long window = plugin.getConfigManager().getAntiBotWindowSeconds() * 1000L;
        Deque<Long> times = joinAttempts.computeIfAbsent(ip, key -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() > window) {
                times.pollFirst();
            }
            boolean limited = times.size() >= max;
            times.addLast(now);
            return limited;
        }
    }

    // ------------------------------------------------------------------
    // Register / login
    // ------------------------------------------------------------------

    public void register(Player player, String password, String confirm) {
        UUID id = player.getUniqueId();
        if (states.get(id) != AuthState.PENDING_REGISTER) {
            player.sendMessage(lang().msg(plugin.getStorage().getUser(id) != null
                    ? "already-registered" : "not-logged-in"));
            return;
        }

        String error = validatePassword(player, password, confirm);
        if (error != null) {
            player.sendMessage(lang().msg(error,
                    "min", String.valueOf(plugin.getConfigManager().getMinPasswordLength()),
                    "max", String.valueOf(plugin.getConfigManager().getMaxPasswordLength())));
            if (error.equals("password-weak")) {
                lang().showTitle(player, "title-weak-password", "title-weak-password-sub");
            } else if (error.equals("passwords-dont-match")) {
                lang().showTitle(player, "title-passwords-dont-match", "title-passwords-dont-match-sub");
            }
            return;
        }

        if (!busy.add(id)) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String hash = plugin.getPasswordHasher().hash(password);
            Bukkit.getScheduler().runTask(plugin, () -> {
                busy.remove(id);
                if (!player.isOnline()) {
                    return;
                }
                if (plugin.getStorage().getUser(id) != null) {
                    player.sendMessage(lang().msg("already-registered"));
                    return;
                }
                plugin.getStorage().createUser(new UserRecord(id, player.getName(), hash,
                        System.currentTimeMillis(), System.currentTimeMillis(), getIp(player)));
                authenticate(player);
                player.sendMessage(lang().msg("register-success"));
                lang().showTitle(player, "title-registered", "title-registered-sub");
            });
        });
    }

    public void login(Player player, String password) {
        UUID id = player.getUniqueId();
        if (states.get(id) != AuthState.PENDING_LOGIN) {
            player.sendMessage(lang().msg(plugin.getStorage().getUser(id) != null
                    ? "already-logged-in" : "not-registered"));
            return;
        }

        long now = System.currentTimeMillis();
        if (isLocked(id)) {
            Long lock = lockUntil.get(id);
            long minutes = Math.max(1, (lock - now) / 60_000);
            player.sendMessage(lang().msg("locked-out", "minutes", String.valueOf(minutes)));
            lang().showTitle(player, "title-locked", "title-locked-sub", "minutes", String.valueOf(minutes));
            return;
        }
        if (lockUntil.remove(id) != null) {
            plugin.getStorage().updateLock(id, 0); // expired lock - clean it up
        }

        UserRecord user = plugin.getStorage().getUser(id);
        if (user == null) {
            player.sendMessage(lang().msg("not-registered"));
            return;
        }

        if (!busy.add(id)) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            boolean correct = plugin.getPasswordHasher().verify(password, user.getPasswordHash());
            Bukkit.getScheduler().runTask(plugin, () -> {
                busy.remove(id);
                if (!player.isOnline()) {
                    return;
                }
                if (correct) {
                    attempts.remove(id);
                    lockUntil.remove(id);
                    plugin.getStorage().updateLock(id, 0);
                    plugin.getStorage().updateLogin(id, getIp(player), System.currentTimeMillis());
                    authenticate(player);
                    player.sendMessage(lang().msg("login-success"));
                    lang().showTitle(player, "title-logged-in", "title-logged-in-sub");
                } else {
                    int used = attempts.merge(id, 1, Integer::sum);
                    int max = plugin.getConfigManager().getMaxLoginAttempts();
                    if (used >= max) {
                        attempts.remove(id);
                        long until = System.currentTimeMillis()
                                + plugin.getConfigManager().getLockoutSeconds() * 1000L;
                        lockUntil.put(id, until);
                        plugin.getStorage().updateLock(id, until);
                        long minutes = Math.max(1, plugin.getConfigManager().getLockoutSeconds() / 60);
                        kick(player, "kick-too-many-attempts", "minutes", String.valueOf(minutes));
                    } else {
                        player.sendMessage(lang().msg("wrong-password",
                                "attempts", String.valueOf(max - used)));
                        lang().showTitle(player, "title-wrong-password", "title-wrong-password-sub",
                                "attempts", String.valueOf(max - used));
                    }
                }
            });
        });
    }

    public void authenticate(Player player) {
        UUID id = player.getUniqueId();
        states.remove(id);
        joinTime.remove(id);
        warned.remove(id);
        lastPrompt.remove(id);
        captchaAnswers.remove(id);
        captchaQuestions.remove(id);
        captchaAttempts.remove(id);
        plugin.getAuthRoom().returnToGame(player);
        plugin.getStorage().clearPending(id);
        // Announce the join only now - the player is really in the game.
        announceJoin(player);
    }

    public void announceJoin(Player player) {
        broadcast(lang().msg("join-message", "player", player.getName()));
    }

    public void announceQuit(Player player) {
        broadcast(lang().msg("quit-message", "player", player.getName()));
    }

    /** Same plain output for players and console - avoids the "System chat:" log prefix. */
    private void broadcast(Component message) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.sendMessage(message);
        }
        Bukkit.getConsoleSender().sendMessage(message);
    }

    private String validatePassword(Player player, String password, String confirm) {
        if (!password.equals(confirm)) {
            return "passwords-dont-match";
        }
        if (password.contains(" ")) {
            return "password-no-spaces";
        }
        if (password.length() < plugin.getConfigManager().getMinPasswordLength()) {
            return "password-too-short";
        }
        if (password.length() > plugin.getConfigManager().getMaxPasswordLength()) {
            return "password-too-long";
        }
        if (password.equalsIgnoreCase(player.getName())) {
            return "password-same-as-username";
        }
        if (isWeak(password)) {
            return "password-weak";
        }
        return null;
    }

    private boolean isWeak(String password) {
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON_PASSWORDS.contains(lower)) {
            return true;
        }
        if (password.chars().allMatch(c -> c == password.charAt(0))) {
            return true;
        }
        if ("0123456789".contains(lower) || "9876543210".contains(lower)) {
            return true;
        }
        return "abcdefghijklmnopqrstuvwxyz".contains(lower);
    }

    // ------------------------------------------------------------------
    // Timeout / kicks
    // ------------------------------------------------------------------

    public void timeoutKick(Player player) {
        kick(player, "kick-timeout");
    }

    public void kick(Player player, String key, String... placeholders) {
        Component reason = lang().msg(key, placeholders);
        player.kick(reason);
    }

    // ------------------------------------------------------------------
    // Admin actions
    // ------------------------------------------------------------------

    public void adminUnregister(CommandSender sender, String name) {
        UserRecord user = plugin.getStorage().getUserByName(name);
        if (user == null) {
            sender.sendMessage(lang().msg("player-not-found", "player", name));
            return;
        }
        plugin.getStorage().deleteUser(user.getUuid());
        Player online = Bukkit.getPlayer(user.getUuid());
        if (online != null) {
            states.remove(online.getUniqueId());
            online.kick(lang().msg("admin-unregistered", "player", user.getName()));
        }
        sender.sendMessage(lang().msg("admin-unregistered", "player", user.getName()));
    }

    public void adminForceLogin(CommandSender sender, String name) {
        Player target = Bukkit.getPlayerExact(name);
        if (target == null) {
            sender.sendMessage(lang().msg("player-not-found", "player", name));
            return;
        }
        if (!isPending(target)) {
            sender.sendMessage(lang().msg("already-logged-in"));
            return;
        }
        authenticate(target);
        target.sendMessage(lang().msg("login-success"));
        lang().showTitle(target, "title-logged-in", "title-logged-in-sub");
        sender.sendMessage(lang().msg("admin-forced-login", "player", target.getName()));
    }

    public void adminChangePassword(CommandSender sender, String name, String newPassword) {
        UserRecord user = plugin.getStorage().getUserByName(name);
        if (user == null) {
            sender.sendMessage(lang().msg("player-not-found", "player", name));
            return;
        }
        if (newPassword.length() < plugin.getConfigManager().getMinPasswordLength()
                || newPassword.length() > plugin.getConfigManager().getMaxPasswordLength()) {
            sender.sendMessage(lang().msg("password-too-short",
                    "min", String.valueOf(plugin.getConfigManager().getMinPasswordLength()),
                    "max", String.valueOf(plugin.getConfigManager().getMaxPasswordLength())));
            return;
        }
        if (newPassword.contains(" ")) {
            sender.sendMessage(lang().msg("password-no-spaces"));
            return;
        }
        if (newPassword.equalsIgnoreCase(user.getName())) {
            sender.sendMessage(lang().msg("password-same-as-username"));
            return;
        }
        if (isWeak(newPassword)) {
            sender.sendMessage(lang().msg("password-weak"));
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String hash = plugin.getPasswordHasher().hash(newPassword);
            Bukkit.getScheduler().runTask(plugin, () -> {
                plugin.getStorage().updatePassword(user.getUuid(), hash);
                sender.sendMessage(lang().msg("admin-password-changed", "player", user.getName()));
            });
        });
    }
}
