package com.vemomsmp.shardshop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Keeps Shard balances in memory and in data.yml (balances.<uuid>: <amount>). */
public class ShardManager {

    private final Map<UUID, Long> balances = new HashMap<>();
    private final ShardShopPlugin plugin;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public ShardManager(ShardShopPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), plugin.getConfig().getString("storage.file", "data.yml"));
    }

    public void load() {
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create data.yml: " + e.getMessage());
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        balances.clear();
        if (dataConfig.isConfigurationSection("balances")) {
            ConfigurationSection section = dataConfig.getConfigurationSection("balances");
            for (String key : section.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(key);
                    balances.put(uuid, dataConfig.getLong("balances." + key));
                } catch (IllegalArgumentException ignored) {
                    // skip malformed keys
                }
            }
        }
    }

    public void saveAll() {
        for (Map.Entry<UUID, Long> entry : balances.entrySet()) {
            dataConfig.set("balances." + entry.getKey().toString(), entry.getValue());
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save data.yml: " + e.getMessage());
        }
    }

    public long getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 0L);
    }

    public void setBalance(UUID uuid, long amount) {
        balances.put(uuid, Math.max(0L, amount));
    }

    public void addBalance(UUID uuid, long amount) {
        setBalance(uuid, getBalance(uuid) + amount);
    }

    /** @return false (and changes nothing) if the player doesn't have enough. */
    public boolean removeBalance(UUID uuid, long amount) {
        long current = getBalance(uuid);
        if (current < amount) return false;
        balances.put(uuid, current - amount);
        return true;
    }

    public void startPlaytimeTask() {
        int intervalMinutes = plugin.getConfig().getInt("economy.interval-minutes", 5);
        long intervalTicks = Math.max(1, intervalMinutes) * 60L * 20L;
        final long reward = plugin.getConfig().getLong("economy.shards-per-interval", 1L);
        final boolean requirePerm = plugin.getConfig().getBoolean("economy.require-permission", false);
        final String perm = plugin.getConfig().getString("economy.permission", "shardshop.earn");

        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    if (requirePerm && !player.hasPermission(perm)) continue;
                    addBalance(player.getUniqueId(), reward);
                }
                saveAll();
            }
        }.runTaskTimer(plugin, intervalTicks, intervalTicks);
    }
}
