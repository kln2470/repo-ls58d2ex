package com.adventureprefix.review;

import com.adventureprefix.config.ConfigManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Wires GUI clicks (approve/reject) and the chat-capture flow for entering reject reasons. */
public final class ReviewListener implements Listener {

    private final Plugin plugin;
    private final ReviewService review;
    private final ConfigManager cfg;
    private final Map<UUID, UUID> pendingReason = new ConcurrentHashMap<>(); // admin -> target

    public ReviewListener(Plugin plugin, ReviewService review, ConfigManager cfg) {
        this.plugin = plugin;
        this.review = review;
        this.cfg = cfg;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof ReviewGui gui)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player admin)) {
            return;
        }
        if (event.getRawSlot() < 0 || event.getRawSlot() >= event.getView().getTopInventory().getSize()) {
            return;
        }
        UUID target = gui.targetAt(event.getRawSlot());
        if (target == null) {
            return;
        }
        String targetName = nameOf(target);

        if (event.isLeftClick()) {
            ReviewService.Result result = review.approve(target, admin);
            handleResult(admin, result, targetName, true);
            ReviewGui.open(admin, review, cfg);
        } else if (event.isRightClick()) {
            pendingReason.put(admin.getUniqueId(), target);
            admin.closeInventory();
            cfg.messages().send(admin, "review.enter-reason", "player", targetName);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player admin = event.getPlayer();
        UUID target = pendingReason.remove(admin.getUniqueId());
        if (target == null) {
            return;
        }
        event.setCancelled(true);
        String reason = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        String targetName = nameOf(target);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (reason.equalsIgnoreCase("cancel")) {
                cfg.messages().send(admin, "review.reason-cancelled");
                return;
            }
            ReviewService.Result result = review.reject(target, admin, reason);
            handleResult(admin, result, targetName, false);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingReason.remove(event.getPlayer().getUniqueId());
    }

    private void handleResult(Player admin, ReviewService.Result result, String targetName, boolean approve) {
        switch (result) {
            case OK -> cfg.messages().send(admin, approve ? "review.approved" : "review.rejected",
                    "player", targetName);
            case ALREADY_HANDLED -> cfg.messages().send(admin, "review.already-handled");
            case NOT_FOUND -> cfg.messages().send(admin, "general.player-not-found", "player", targetName);
        }
    }

    private String nameOf(UUID uuid) {
        OfflinePlayer p = Bukkit.getOfflinePlayer(uuid);
        return p.getName() != null ? p.getName() : uuid.toString();
    }
}
