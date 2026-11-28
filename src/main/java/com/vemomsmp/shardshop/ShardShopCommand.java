package com.vemomsmp.shardshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/** /shardshop - opens the Shard Shop menu. */
public class ShardShopCommand implements CommandExecutor {

    public static final String GUI_TITLE = ChatColor.translateAlternateColorCodes('&', "&b&lShard Shop");
    public static final int DRILL_SLOT = 11;
    public static final int SELL_AXE_SLOT = 15;

    private final ShardShopPlugin plugin;

    public ShardShopCommand(ShardShopPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the shard shop.");
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission("shardshop.use")) {
            player.sendMessage(ChatColor.RED + "You don't have permission to use the shard shop.");
            return true;
        }

        FileConfiguration cfg = plugin.getConfig();
        Inventory gui = Bukkit.createInventory(null, 27, GUI_TITLE);

        long drillPrice = cfg.getLong("shop.drill.price", 500L);
        int drillUses = cfg.getInt("shop.drill.uses", 1000);
        Material drillMat = Material.matchMaterial(cfg.getString("drill.material", "NETHERITE_PICKAXE"));
        if (drillMat == null) drillMat = Material.NETHERITE_PICKAXE;
        double hours = cfg.getDouble("drill.lifetime-hours", 24.0);
        String lasts = hours > 0
                ? "&8Lasts: &f" + (hours == Math.floor(hours) ? String.valueOf((long) hours) : String.valueOf(hours)) + " hours"
                : null;
        gui.setItem(DRILL_SLOT, buildListing(drillMat, "&b&lShard Drill", drillPrice, drillUses,
                "&7Mines a 3x3 area of blocks", "&7in the direction you're digging.", lasts));

        long axePrice = cfg.getLong("shop.sellaxe.price", cfg.getLong("shop.sellwand.price", 900L));
        int axeUses = cfg.getInt("shop.sellaxe.uses", cfg.getInt("shop.sellwand.uses", 10000));
        Material axeMat = Material.matchMaterial(cfg.getString("sellaxe.material", "GOLDEN_AXE"));
        if (axeMat == null) axeMat = Material.GOLDEN_AXE;
        gui.setItem(SELL_AXE_SLOT, buildListing(axeMat, "&6&lSell Axe", axePrice, axeUses,
                "&7Right-click a chest to sell", "&7everything inside at shop prices.", null));

        player.openInventory(gui);
        return true;
    }

    private ItemStack buildListing(Material material, String name, long price, int uses,
                                   String desc1, String desc2, String extra) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
            String[] lines = new String[extra == null ? 5 : 6];
            lines[0] = ChatColor.translateAlternateColorCodes('&', desc1);
            lines[1] = ChatColor.translateAlternateColorCodes('&', desc2);
            lines[2] = ChatColor.DARK_GRAY + "Uses: " + ChatColor.WHITE + uses;
            if (extra != null) {
                lines[3] = ChatColor.translateAlternateColorCodes('&', extra);
                lines[4] = "";
                lines[5] = ChatColor.GRAY + "Price: " + ChatColor.AQUA + price + " Shards";
            } else {
                lines[3] = "";
                lines[4] = ChatColor.GRAY + "Price: " + ChatColor.AQUA + price + " Shards";
            }
            meta.setLore(Arrays.asList(lines));
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
