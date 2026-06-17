package com.adventureprefix;

import com.adventureprefix.command.AdventurePrefixCommand;
import com.adventureprefix.config.ConfigManager;
import com.adventureprefix.entitlement.EntitlementService;
import com.adventureprefix.papi.PapiResolver;
import com.adventureprefix.papi.PrefixExpansion;
import com.adventureprefix.pay.AdventurePrefixApi;
import com.adventureprefix.pay.AdventurePrefixApiImpl;
import com.adventureprefix.prefix.PrefixService;
import com.adventureprefix.review.ReviewListener;
import com.adventureprefix.review.ReviewService;
import com.adventureprefix.storage.StorageProvider;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

public final class AdventurePrefixPlugin extends JavaPlugin {

    private final PapiResolver papi = new PapiResolver();
    private ConfigManager configManager;
    private EntitlementService entitlements;
    private StorageProvider storage;

    @Override
    public void onEnable() {
        papi.detect();
        configManager = new ConfigManager(this, papi);
        configManager.load();

        entitlements = new EntitlementService(configManager);
        if (!openStorage()) {
            getLogger().severe("Storage initialisation failed; disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        PrefixService prefixes = new PrefixService(configManager, entitlements);
        ReviewService review = new ReviewService(configManager, entitlements);
        AdventurePrefixApi api = new AdventurePrefixApiImpl(entitlements, configManager);
        getServer().getServicesManager().register(AdventurePrefixApi.class, api, this, ServicePriority.Normal);

        getServer().getPluginManager().registerEvents(new ReviewListener(this, review, configManager), this);

        AdventurePrefixCommand command = new AdventurePrefixCommand(
                configManager, entitlements, prefixes, review, api, this::reloadAll, version());
        PluginCommand pluginCommand = getCommand("aprefix");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        if (papi.enabled()) {
            new PrefixExpansion(prefixes, entitlements, version()).register();
            getLogger().info("Hooked into PlaceholderAPI.");
        }

        long ticks = configManager.config().scanIntervalMinutes() * 60L * 20L;
        getServer().getScheduler().runTaskTimer(this, entitlements::expireScan, ticks, ticks);

        getLogger().info("AdventurePrefix enabled (engine=" + configManager.config().engineId()
                + ", storage=" + configManager.config().storageType() + ").");
    }

    @Override
    public void onDisable() {
        if (storage != null) {
            storage.close();
        }
        getLogger().info("AdventurePrefix disabled.");
    }

    private boolean openStorage() {
        try {
            storage = configManager.createStorage();
            storage.init();
            entitlements.bindStorage(storage);
            entitlements.loadFromStorage();
            return true;
        } catch (Exception ex) {
            getLogger().severe("Failed to open storage: " + ex.getMessage());
            return false;
        }
    }

    private void reloadAll() {
        configManager.reload();
        StorageProvider old = storage;
        if (openStorage() && old != null && old != storage) {
            old.close();
        }
    }

    private String version() {
        return getPluginMeta().getVersion();
    }
}
