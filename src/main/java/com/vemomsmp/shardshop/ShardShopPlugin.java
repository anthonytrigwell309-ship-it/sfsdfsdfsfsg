package com.vemomsmp.shardshop;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;

public class ShardShopPlugin extends JavaPlugin {

    private static ShardShopPlugin instance;

    private final Map<String, Double> sellPrices = new HashMap<>();
    private ShardManager shardManager;
    private CustomItems customItems;
    private VaultHook vaultHook;
    private DrillListener drillListener;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        shardManager = new ShardManager(this);
        shardManager.load();
        customItems = new CustomItems(this);
        loadSellPrices();

        getCommand("shardshop").setExecutor(new ShardShopCommand(this));
        getCommand("shards").setExecutor(new ShardsCommand(this));
        getCommand("drill").setExecutor(new DrillCommand(this));

        drillListener = new DrillListener(this);
        register(new ShopGUIListener(this));
        register(drillListener);
        register(new SellAxeListener(this));
        register(new SpawnerListener(this));

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new ShardsExpansion(this).register();
            getLogger().info("Hooked into PlaceholderAPI (%shards_balance%).");
        } else {
            getLogger().warning("PlaceholderAPI not found - %shards_balance% placeholder will not be available.");
        }

        vaultHook = new VaultHook(this);
        if (vaultHook.isEnabled()) {
            getLogger().info("Hooked into Vault - the Sell Axe is active.");
        } else {
            getLogger().warning("Vault (with an economy plugin) not found - the Sell Axe will not work until it is.");
        }

        shardManager.startPlaytimeTask();

        // every 30 seconds: remove expired drills, stamp old ones, warn about drills about to expire
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                drillListener.scan(p);
            }
        }, 600L, 600L);

        getLogger().info("ShardShop enabled.");
    }

    @Override
    public void onDisable() {
        if (shardManager != null) {
            shardManager.saveAll();
        }
    }

    private void register(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    private void loadSellPrices() {
        sellPrices.clear();
        ConfigurationSection section = getConfig().getConfigurationSection("sell-prices");
        if (section == null) return;
        for (String material : section.getKeys(false)) {
            sellPrices.put(material.toUpperCase(), section.getDouble(material));
        }
    }

    public static ShardShopPlugin getInstance() {
        return instance;
    }

    public ShardManager getShardManager() {
        return shardManager;
    }

    public CustomItems getCustomItems() {
        return customItems;
    }

    public VaultHook getVaultHook() {
        return vaultHook;
    }

    public Map<String, Double> getSellPrices() {
        return sellPrices;
    }
}
