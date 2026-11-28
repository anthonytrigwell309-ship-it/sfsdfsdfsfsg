package com.vemomsmp.shardshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/** /drill [player] - hands out a Shard Drill. */
public class DrillCommand implements CommandExecutor {

    private final ShardShopPlugin plugin;

    public DrillCommand(ShardShopPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("shardshop.drill.command")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }

        Player target;
        if (args.length >= 1) {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found or not online.");
                return true;
            }
        } else if (sender instanceof Player) {
            target = (Player) sender;
        } else {
            sender.sendMessage(ChatColor.RED + "Specify a player: /drill <player>");
            return true;
        }

        ItemStack drill = plugin.getCustomItems().createDrill();
        Map<Integer, ItemStack> leftover = target.getInventory().addItem(drill);
        for (ItemStack extra : leftover.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), extra);
        }
        target.sendMessage(ChatColor.GREEN + "You received a Shard Drill.");
        if (!target.equals(sender)) {
            sender.sendMessage(ChatColor.GREEN + "Gave a Shard Drill to " + target.getName() + ".");
        }
        return true;
    }
}
