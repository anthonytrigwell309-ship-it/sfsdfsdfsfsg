package com.vemomsmp.shardshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /shards <give|take|set|balance> [player] [amount] */
public class ShardsCommand implements CommandExecutor {

    private final ShardShopPlugin plugin;

    public ShardsCommand(ShardShopPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /shards <give|take|set|balance> [player] [amount]");
            return true;
        }
        String sub = args[0].toLowerCase();
        ShardManager shards = plugin.getShardManager();

        if (sub.equals("balance")) {
            Player target;
            if (args.length >= 2) {
                target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "Player not found or not online.");
                    return true;
                }
            } else if (sender instanceof Player) {
                target = (Player) sender;
            } else {
                sender.sendMessage(ChatColor.RED + "Specify a player.");
                return true;
            }
            long bal = shards.getBalance(target.getUniqueId());
            sender.sendMessage(ChatColor.AQUA + target.getName() + " has " + bal + " Shards.");
            return true;
        }

        if (!sub.equals("give") && !sub.equals("take") && !sub.equals("set")) {
            sender.sendMessage(ChatColor.RED + "Usage: /shards <give|take|set|balance> [player] [amount]");
            return true;
        }
        if (!sender.hasPermission("shardshop.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to do that.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Specify a player.");
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /shards " + sub + " <player> <amount>");
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        long amount;
        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Amount must be a whole number.");
            return true;
        }
        if (amount < 0) {
            sender.sendMessage(ChatColor.RED + "Amount must be a whole number.");
            return true;
        }

        String name = target.getName() != null ? target.getName() : args[1];
        switch (sub) {
            case "give":
                shards.addBalance(target.getUniqueId(), amount);
                sender.sendMessage(ChatColor.GREEN + "Gave " + amount + " Shards to " + name + ".");
                break;
            case "take":
                if (!shards.removeBalance(target.getUniqueId(), amount)) {
                    sender.sendMessage(ChatColor.RED + name + " only has " + shards.getBalance(target.getUniqueId()) + " Shards.");
                    return true;
                }
                sender.sendMessage(ChatColor.GREEN + "Took " + amount + " Shards from " + name + ".");
                break;
            default:
                shards.setBalance(target.getUniqueId(), amount);
                sender.sendMessage(ChatColor.GREEN + "Set " + name + "'s Shards to " + amount + ".");
                break;
        }
        shards.saveAll();
        return true;
    }
}
