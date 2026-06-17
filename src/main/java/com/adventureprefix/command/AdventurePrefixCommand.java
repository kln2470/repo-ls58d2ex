package com.adventureprefix.command;

import com.adventureprefix.Permissions;
import com.adventureprefix.config.ConfigManager;
import com.adventureprefix.entitlement.EntitlementService;
import com.adventureprefix.entitlement.SetResult;
import com.adventureprefix.model.Entitlement;
import com.adventureprefix.model.Plan;
import com.adventureprefix.model.PlanType;
import com.adventureprefix.model.PrefixDefinition;
import com.adventureprefix.pay.AdventurePrefixApi;
import com.adventureprefix.prefix.PrefixService;
import com.adventureprefix.review.ReviewGui;
import com.adventureprefix.review.ReviewService;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class AdventurePrefixCommand implements CommandExecutor, TabCompleter {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final ConfigManager cfg;
    private final EntitlementService entitlements;
    private final PrefixService prefixes;
    private final ReviewService review;
    private final AdventurePrefixApi api;
    private final Runnable reloadHook;
    private final String version;

    public AdventurePrefixCommand(ConfigManager cfg, EntitlementService entitlements, PrefixService prefixes,
                                  ReviewService review, AdventurePrefixApi api, Runnable reloadHook, String version) {
        this.cfg = cfg;
        this.entitlements = entitlements;
        this.prefixes = prefixes;
        this.review = review;
        this.api = api;
        this.reloadHook = reloadHook;
        this.version = version;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return help(sender);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "help" -> help(sender);
            case "reload" -> reload(sender);
            case "version" -> version(sender);
            case "custom" -> custom(sender, args);
            case "status" -> status(sender, args);
            case "team" -> team(sender, args);
            case "preview" -> preview(sender, args);
            case "list" -> list(sender);
            case "engine" -> engine(sender, args);
            case "grant" -> grant(sender, args);
            case "revoke" -> revoke(sender, args);
            case "set" -> set(sender, args);
            case "clear" -> clear(sender, args);
            case "admin" -> admin(sender, args);
            default -> {
                cfg.messages().send(sender, "general.unknown-command");
                yield true;
            }
        };
    }

    /* ----------------------------- subcommands ----------------------------- */

    private boolean help(CommandSender sender) {
        sender.sendMessage(cfg.messages().component("help.header"));
        cfg.messages().lines("help.lines").forEach(sender::sendMessage);
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (notAdmin(sender)) {
            return true;
        }
        reloadHook.run();
        cfg.messages().send(sender, "general.reload-success");
        return true;
    }

    private boolean version(CommandSender sender) {
        sender.sendMessage(cfg.text().render("&#55FFAAAdventurePrefix &7v" + version));
        return true;
    }

    private boolean custom(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            cfg.messages().send(sender, "general.player-only");
            return true;
        }
        if (!player.hasPermission(Permissions.USE)) {
            cfg.messages().send(sender, "general.no-permission");
            return true;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("clear")) {
            entitlements.clearCustomPrefix(player.getUniqueId());
            cfg.messages().send(player, "custom.cleared");
            return true;
        }
        if (args.length < 2) {
            cfg.messages().send(player, "custom.set-preview", "preview", "");
            return true;
        }
        String template = join(args, 1);
        SetResult result = entitlements.setCustomPrefix(player.getUniqueId(), template);
        if (result == SetResult.SUCCESS) {
            player.sendMessage(cfg.messages().component(player, "custom.set-success", "preview", template));
            cfg.sounds().play(player, "submit-success");
            review.notifySubmission(player, template);
        } else {
            sendSetError(player, result);
            cfg.sounds().play(player, "error");
        }
        return true;
    }

    private boolean status(CommandSender sender, String[] args) {
        OfflinePlayer target;
        if (args.length >= 2) {
            target = resolve(args[1]);
            if (target == null) {
                cfg.messages().send(sender, "general.player-not-found", "player", args[1]);
                return true;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            cfg.messages().send(sender, "general.player-only");
            return true;
        }
        String name = displayName(target);
        Optional<Entitlement> opt = entitlements.entitlementForPlayer(target.getUniqueId());
        if (opt.isEmpty()) {
            cfg.messages().send(sender, "status.none", "player", name);
            return true;
        }
        Entitlement e = opt.get();
        String planLabel = planLabel(e.planId());
        if (!e.activated()) {
            cfg.messages().send(sender, "status.not-activated", "player", name, "plan", planLabel);
            return true;
        }
        long days = Math.max(0, Duration.between(Instant.now(), e.expiresAt()).toDays());
        cfg.messages().send(sender, "status.active",
                "player", name, "plan", planLabel,
                "days", String.valueOf(days),
                "expires", TIME_FORMAT.format(e.expiresAt()));
        return true;
    }

    private boolean team(CommandSender sender, String[] args) {
        if (!(sender instanceof Player owner)) {
            cfg.messages().send(sender, "general.player-only");
            return true;
        }
        Optional<Entitlement> opt = entitlements.entitlementOf(owner.getUniqueId());
        if (opt.isEmpty() || opt.get().type() != PlanType.TEAM) {
            cfg.messages().send(owner, "team.not-owner");
            return true;
        }
        Entitlement e = opt.get();
        String action = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "list";
        switch (action) {
            case "add" -> {
                if (args.length < 3) {
                    cfg.messages().send(owner, "general.unknown-command");
                    return true;
                }
                OfflinePlayer target = resolve(args[2]);
                if (target == null) {
                    cfg.messages().send(owner, "general.player-not-found", "player", args[2]);
                    return true;
                }
                int max = Math.max(0, cfg.config().plan(e.planId()).size() - 1);
                if (e.members().contains(target.getUniqueId())) {
                    cfg.messages().send(owner, "team.already-member");
                } else if (e.members().size() >= max) {
                    cfg.messages().send(owner, "team.full", "max", String.valueOf(max));
                } else if (entitlements.addTeamMember(owner.getUniqueId(), target.getUniqueId())) {
                    cfg.messages().send(owner, "team.added", "player", displayName(target));
                }
            }
            case "remove" -> {
                if (args.length < 3) {
                    cfg.messages().send(owner, "general.unknown-command");
                    return true;
                }
                OfflinePlayer target = resolve(args[2]);
                if (target == null) {
                    cfg.messages().send(owner, "general.player-not-found", "player", args[2]);
                    return true;
                }
                if (entitlements.removeTeamMember(owner.getUniqueId(), target.getUniqueId())) {
                    cfg.messages().send(owner, "team.removed", "player", displayName(target));
                } else {
                    cfg.messages().send(owner, "team.not-member");
                }
            }
            default -> {
                String expires = e.activated() ? TIME_FORMAT.format(e.expiresAt()) : "-";
                cfg.messages().send(owner, "team.list-header", "expires", expires);
                for (java.util.UUID m : e.members()) {
                    cfg.messages().send(owner, "team.list-entry", "player", displayName(Bukkit.getOfflinePlayer(m)));
                }
            }
        }
        return true;
    }

    private boolean preview(CommandSender sender, String[] args) {
        if (!sender.hasPermission(Permissions.USE)) {
            cfg.messages().send(sender, "general.no-permission");
            return true;
        }
        if (args.length < 2) {
            cfg.messages().send(sender, "general.unknown-command");
            return true;
        }
        String template = join(args, 1);
        OfflinePlayer p = sender instanceof Player pl ? pl : null;
        Component preview = p != null ? cfg.text().render(p, template) : cfg.text().render(template);
        sender.sendMessage(cfg.messages().component("custom.set-preview", "preview", "").append(preview));
        return true;
    }

    private boolean list(CommandSender sender) {
        if (notAdmin(sender)) {
            return true;
        }
        List<PrefixDefinition> defs = cfg.config().prefixDefinitions();
        if (defs.isEmpty()) {
            sender.sendMessage(cfg.text().render("&7(没有已定义的组前缀)"));
            return true;
        }
        for (PrefixDefinition def : defs) {
            Component line = cfg.text().render("&e" + def.id() + " &7(w" + def.weight() + ", "
                    + def.permission() + ") &7=> ").append(cfg.text().render(def.format()));
            sender.sendMessage(line);
        }
        return true;
    }

    private boolean engine(CommandSender sender, String[] args) {
        if (notAdmin(sender)) {
            return true;
        }
        if (args.length < 2) {
            cfg.messages().send(sender, "engine.invalid");
            return true;
        }
        if (cfg.setEngine(args[1])) {
            cfg.messages().send(sender, "engine.switched", "engine", args[1].toLowerCase(Locale.ROOT));
        } else {
            cfg.messages().send(sender, "engine.invalid");
        }
        return true;
    }

    private boolean grant(CommandSender sender, String[] args) {
        if (notAdmin(sender)) {
            return true;
        }
        if (args.length < 3) {
            cfg.messages().send(sender, "general.unknown-command");
            return true;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            cfg.messages().send(sender, "general.player-not-found", "player", args[1]);
            return true;
        }
        int planId;
        try {
            planId = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            cfg.messages().send(sender, "general.invalid-number");
            return true;
        }
        if (!api.planExists(planId)) {
            cfg.messages().send(sender, "grant.invalid-plan", "plan", String.valueOf(planId));
            return true;
        }
        boolean renew = args.length >= 4 && args[3].equalsIgnoreCase("renew");
        api.grant(target.getUniqueId(), planId, renew);
        cfg.messages().send(sender, "grant.granted", "player", displayName(target), "plan", planLabel(planId));
        if (target.isOnline() && target.getPlayer() != null) {
            cfg.messages().send(target.getPlayer(), "grant.received", "plan", planLabel(planId));
        }
        return true;
    }

    private boolean revoke(CommandSender sender, String[] args) {
        if (notAdmin(sender)) {
            return true;
        }
        if (args.length < 2) {
            cfg.messages().send(sender, "general.unknown-command");
            return true;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            cfg.messages().send(sender, "general.player-not-found", "player", args[1]);
            return true;
        }
        api.revoke(target.getUniqueId());
        cfg.messages().send(sender, "grant.revoked", "player", displayName(target));
        return true;
    }

    private boolean set(CommandSender sender, String[] args) {
        if (notAdmin(sender)) {
            return true;
        }
        if (args.length < 3) {
            cfg.messages().send(sender, "general.unknown-command");
            return true;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            cfg.messages().send(sender, "general.player-not-found", "player", args[1]);
            return true;
        }
        String template = join(args, 2);
        java.util.UUID adminId = sender instanceof Player p ? p.getUniqueId() : new java.util.UUID(0, 0);
        SetResult result = entitlements.setAdminPrefix(target.getUniqueId(), adminId, template);
        if (result == SetResult.SUCCESS) {
            sender.sendMessage(cfg.messages().component(target, "custom.admin-set",
                    "player", displayName(target), "preview", template));
        } else {
            sendSetError(sender, result);
        }
        return true;
    }

    private boolean clear(CommandSender sender, String[] args) {
        if (notAdmin(sender)) {
            return true;
        }
        if (args.length < 2) {
            cfg.messages().send(sender, "general.unknown-command");
            return true;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            cfg.messages().send(sender, "general.player-not-found", "player", args[1]);
            return true;
        }
        entitlements.clearCustomPrefix(target.getUniqueId());
        cfg.messages().send(sender, "custom.admin-cleared", "player", displayName(target));
        return true;
    }

    private boolean admin(CommandSender sender, String[] args) {
        if (notAdmin(sender)) {
            return true;
        }
        if (!(sender instanceof Player player)) {
            cfg.messages().send(sender, "general.player-only");
            return true;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("log")) {
            ReviewGui.open(player, review, cfg);
        } else {
            cfg.messages().send(sender, "general.unknown-command");
        }
        return true;
    }

    /* ----------------------------- helpers ----------------------------- */

    private void sendSetError(CommandSender sender, SetResult result) {
        switch (result) {
            case NO_ENTITLEMENT -> cfg.messages().send(sender, "custom.no-entitlement");
            case LOCKED -> cfg.messages().send(sender, "custom.locked");
            case TOO_SHORT -> cfg.messages().send(sender, "custom.too-short",
                    "min", String.valueOf(cfg.config().lengthMin()));
            case TOO_LONG -> cfg.messages().send(sender, "custom.too-long",
                    "max", String.valueOf(cfg.config().lengthMax()), "count", "");
            case ILLEGAL -> cfg.messages().send(sender, "custom.illegal-char");
            case PROFANITY -> cfg.messages().send(sender, "custom.profanity");
            default -> {
            }
        }
    }

    private boolean notAdmin(CommandSender sender) {
        if (!sender.hasPermission(Permissions.ADMIN)) {
            cfg.messages().send(sender, "general.no-permission");
            return true;
        }
        return false;
    }

    private String planLabel(int planId) {
        Plan plan = cfg.config().plan(planId);
        if (plan == null) {
            return "#" + planId;
        }
        return "#" + planId + " (" + plan.type().name().toLowerCase(Locale.ROOT) + ", " + plan.duration() + ")";
    }

    @SuppressWarnings("deprecation")
    private OfflinePlayer resolve(String nameOrUuid) {
        try {
            return Bukkit.getOfflinePlayer(java.util.UUID.fromString(nameOrUuid));
        } catch (IllegalArgumentException ignored) {
            // not a UUID; fall through to name resolution
        }
        Player online = Bukkit.getPlayerExact(nameOrUuid);
        if (online != null) {
            return online;
        }
        OfflinePlayer off = Bukkit.getOfflinePlayer(nameOrUuid);
        if (off.hasPlayedBefore() || off.isOnline()) {
            return off;
        }
        return null;
    }

    private String displayName(OfflinePlayer player) {
        return player.getName() != null ? player.getName() : player.getUniqueId().toString();
    }

    private static String join(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    /* ----------------------------- tab completion ----------------------------- */

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("help", "custom", "status", "team", "preview", "version"));
            if (sender.hasPermission(Permissions.ADMIN)) {
                subs.addAll(List.of("reload", "list", "engine", "grant", "revoke", "set", "clear", "admin"));
            }
            return filter(subs, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            switch (sub) {
                case "custom" -> {
                    return filter(List.of("clear"), args[1]);
                }
                case "team" -> {
                    return filter(List.of("add", "remove", "list"), args[1]);
                }
                case "engine" -> {
                    return filter(List.of("native", "minimessage"), args[1]);
                }
                case "admin" -> {
                    return filter(List.of("log"), args[1]);
                }
                case "grant", "revoke", "set", "clear", "status" -> {
                    return filter(onlinePlayerNames(), args[1]);
                }
                default -> {
                    return out;
                }
            }
        }
        if (args.length == 3) {
            if (sub.equals("grant")) {
                return filter(planIds(), args[2]);
            }
            if (sub.equals("team") && (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
                return filter(onlinePlayerNames(), args[2]);
            }
        }
        if (args.length == 4 && sub.equals("grant")) {
            return filter(List.of("renew"), args[3]);
        }
        return out;
    }

    private List<String> onlinePlayerNames() {
        List<String> names = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            names.add(p.getName());
        }
        return names;
    }

    private List<String> planIds() {
        List<String> ids = new ArrayList<>();
        cfg.config().plans().keySet().forEach(id -> ids.add(String.valueOf(id)));
        return ids;
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(option);
            }
        }
        return out;
    }
}
