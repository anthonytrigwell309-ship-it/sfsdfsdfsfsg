package com.vemomsmp.shardshop;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

public class ShardsExpansion extends PlaceholderExpansion {

    private final ShardShopPlugin plugin;

    public ShardsExpansion(ShardShopPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "shards";
    }

    @Override
    public String getAuthor() {
        return "VemomSMP";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) return "";
        if (params.equalsIgnoreCase("balance")) {
            return String.valueOf(plugin.getShardManager().getBalance(player.getUniqueId()));
        }
        return null;
    }
}
