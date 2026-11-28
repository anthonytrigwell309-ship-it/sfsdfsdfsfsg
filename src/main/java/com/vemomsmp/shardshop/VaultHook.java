package com.vemomsmp.shardshop;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

public class VaultHook {

    private final ShardShopPlugin plugin;
    private Economy economy;

    public VaultHook(ShardShopPlugin plugin) {
        this.plugin = plugin;
        refresh();
    }

    /** Economy plugins can register after us, so look again whenever it's needed. */
    private void refresh() {
        if (economy != null) return;
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            economy = rsp.getProvider();
        }
    }

    public boolean isEnabled() {
        refresh();
        return economy != null;
    }

    public void deposit(OfflinePlayer player, double amount) {
        refresh();
        if (economy != null) {
            economy.depositPlayer(player, amount);
        }
    }
}
