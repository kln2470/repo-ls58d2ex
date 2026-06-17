package com.adventureprefix.review;

import com.adventureprefix.config.ConfigManager;
import com.adventureprefix.model.CustomPrefix;
import com.adventureprefix.model.ReviewStatus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Chest GUI for reviewing custom prefixes. Left-click approves, right-click rejects. */
public final class ReviewGui implements InventoryHolder {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final Map<Integer, UUID> slotToTarget = new HashMap<>();
    private Inventory inventory;

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public UUID targetAt(int slot) {
        return slotToTarget.get(slot);
    }

    public static void open(Player admin, ReviewService review, ConfigManager cfg) {
        List<CustomPrefix> queue = review.queue();
        long pending = queue.stream().filter(c -> c.status() == ReviewStatus.PENDING).count();

        int capacity = Math.max(9, Math.min(54, ((Math.min(queue.size(), 54) + 8) / 9) * 9));
        ReviewGui holder = new ReviewGui();
        Component title = cfg.messages().component("review.gui-title", "count", String.valueOf(pending));
        Inventory inv = Bukkit.createInventory(holder, capacity, title);
        holder.inventory = inv;

        int slot = 0;
        for (CustomPrefix cp : queue) {
            if (slot >= capacity) {
                break;
            }
            inv.setItem(slot, holder.buildItem(cfg, review, cp));
            holder.slotToTarget.put(slot, cp.player());
            slot++;
        }
        admin.openInventory(inv);
    }

    private ItemStack buildItem(ConfigManager cfg, ReviewService review, CustomPrefix cp) {
        Material material = switch (cp.status()) {
            case PENDING -> Material.WRITABLE_BOOK;
            case APPROVED -> Material.LIME_DYE;
            case REJECTED -> Material.RED_DYE;
        };
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        OfflinePlayer target = Bukkit.getOfflinePlayer(cp.player());
        String name = target.getName() != null ? target.getName() : cp.player().toString();
        meta.displayName(cfg.text().render("&f" + name));

        List<Component> lore = new ArrayList<>();
        lore.add(cfg.text().render("&7预览：").append(review.renderPreview(target, cp.template())));
        lore.add(cfg.text().render("&7状态：&e" + cp.status().name()));
        lore.add(cfg.text().render("&7提交：&e" + TIME_FORMAT.format(cp.submittedAt())));
        if (cp.status() == ReviewStatus.REJECTED && cp.rejectReason() != null) {
            lore.add(cfg.text().render("&7驳回理由：&f" + cp.rejectReason()));
        }
        if (cp.status() == ReviewStatus.PENDING) {
            lore.add(Component.empty());
            lore.add(cfg.text().render("&a左键 &7通过"));
            lore.add(cfg.text().render("&c右键 &7驳回（需填写理由）"));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
