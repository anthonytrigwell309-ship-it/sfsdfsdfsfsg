package com.vemomsmp.shardshop;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class ShopGUIListener implements Listener {

    private final ShardShopPlugin plugin;

    public ShopGUIListener(ShardShopPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        if (title == null || !title.equals(ShardShopCommand.GUI_TITLE)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        if (slot == ShardShopCommand.DRILL_SLOT) {
            purchase(player, "drill",
                    plugin.getConfig().getLong("shop.drill.price", 500L),
                    plugin.getCustomItems().createDrill(), "Shard Drill");
        } else if (slot == ShardShopCommand.SELL_AXE_SLOT) {
            long price = plugin.getConfig().getLong("shop.sellaxe.price",
                    plugin.getConfig().getLong("shop.sellwand.price", 900L));
            purchase(player, "sellaxe", price, plugin.getCustomItems().createSellAxe(), "Sell Axe");
        }
    }

    private void purchase(Player player, String id, long price, ItemStack reward, String displayName) {
        ShardManager shards = plugin.getShardManager();
        long balance = shards.getBalance(player.getUniqueId());
        if (balance < price) {
            player.sendMessage(ChatColor.RED + "You don't have enough Shards for that! You need " + price + ", you have " + balance + ".");
            return;
        }
        boolean removed = shards.removeBalance(player.getUniqueId(), price);
        if (!removed) {
            player.sendMessage(ChatColor.RED + "Purchase failed.");
            return;
        }
        shards.saveAll();

        Map<Integer, ItemStack> leftover = player.getInventory().addItem(reward);
        for (ItemStack extra : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), extra);
        }
        player.sendMessage(ChatColor.GREEN + "Purchased a " + displayName + " for " + price + " Shards.");
    }
}
