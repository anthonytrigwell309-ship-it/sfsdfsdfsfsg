package com.vemomsmp.shardshop;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.DecimalFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/** Right-click a chest (or barrel) with the Sell Axe to sell everything in it at the shop prices. */
public class SellAxeListener implements Listener {

    private final ShardShopPlugin plugin;

    public SellAxeListener(ShardShopPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        CustomItems items = plugin.getCustomItems();
        if (!items.isSellTool(hand)) return;

        Block block = event.getClickedBlock();
        if (block == null) return;
        Material type = block.getType();
        if (type != Material.CHEST && type != Material.TRAPPED_CHEST && type != Material.BARREL) return;

        // read this BEFORE cancelling - setCancelled(true) also flips useInteractedBlock to DENY
        boolean denied = event.useInteractedBlock() == Event.Result.DENY;

        // never open the chest while holding the axe
        event.setCancelled(true);

        if (!plugin.getConfig().getBoolean("sellaxe.enabled", true)) {
            player.sendMessage(ChatColor.RED + "The Sell Axe is turned off.");
            return;
        }
        if (denied) {
            player.sendMessage(ChatColor.RED + "You can't sell from that chest here.");
            return;
        }
        if (!plugin.getVaultHook().isEnabled()) {
            player.sendMessage(ChatColor.RED + "The Sell Axe isn't available right now (no economy plugin found).");
            return;
        }
        Map<String, Double> prices = plugin.getSellPrices();
        if (prices.isEmpty()) {
            player.sendMessage(ChatColor.RED + "No sell prices have been configured yet.");
            return;
        }

        BlockState state = block.getState();
        if (!(state instanceof Container)) return;
        Inventory inv = ((Container) state).getInventory();
        boolean skipCustom = plugin.getConfig().getBoolean("sellaxe.skip-custom-items", true);

        double total = 0;
        int itemsSold = 0;
        Map<Material, Integer> soldCount = new LinkedHashMap<>();
        Map<Material, Double> soldValue = new LinkedHashMap<>();

        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack == null || stack.getType() == Material.AIR) continue;
            if (items.isShardShopItem(stack)) continue;
            if (stack.getType() == Material.SPAWNER) continue;

            Double price = prices.get(stack.getType().name());
            if (price == null || price <= 0) continue;

            if (skipCustom && stack.hasItemMeta()) {
                ItemMeta meta = stack.getItemMeta();
                if (meta != null && (meta.hasDisplayName() || meta.hasLore() || meta.hasEnchants())) continue;
            }

            double value = price * stack.getAmount();
            total += value;
            itemsSold += stack.getAmount();
            soldCount.merge(stack.getType(), stack.getAmount(), Integer::sum);
            soldValue.merge(stack.getType(), value, Double::sum);
            inv.setItem(i, null);
        }

        if (itemsSold == 0) {
            player.sendMessage(ChatColor.RED + "Nothing in that chest can be sold.");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }

        plugin.getVaultHook().deposit(player, total);

        DecimalFormat df = new DecimalFormat("#,##0.00");
        if (plugin.getConfig().getBoolean("sellaxe.show-sold-items", true)) {
            for (Map.Entry<Material, Integer> e : soldCount.entrySet()) {
                String name = e.getKey().name().toLowerCase().replace('_', ' ');
                player.sendMessage(ChatColor.DARK_GRAY + " - " + ChatColor.WHITE + e.getValue() + "x " + name
                        + ChatColor.DARK_GRAY + " = " + ChatColor.GREEN + "$" + df.format(soldValue.get(e.getKey())));
            }
        }
        player.sendMessage(ChatColor.YELLOW + "Sold " + itemsSold + " items for " + ChatColor.GREEN + "$" + df.format(total) + ChatColor.YELLOW + ".");
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.3f);

        int remaining = items.consumeUse(hand);
        if (remaining == 0) {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
            player.sendMessage(ChatColor.RED + "Your Sell Axe ran out of uses and broke.");
        }
    }
}
