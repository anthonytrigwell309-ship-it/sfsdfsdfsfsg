package com.vemomsmp.shardshop;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** The Shard Drill: mines a 3x3 area, sounds like amethyst, and expires after 24 hours. */
public class DrillListener implements Listener {

    private static final long SCAN_INTERVAL_MS = 30_000L;

    private final ShardShopPlugin plugin;

    public DrillListener(ShardShopPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (event.isCancelled()) return;
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        CustomItems items = plugin.getCustomItems();
        if (!items.isDrill(tool)) return;

        // old drills (bought before the 24h rule) get their 24 hours the first time they're used
        items.ensureExpiry(tool);
        if (items.isExpired(tool)) {
            event.setCancelled(true);
            breakDrill(player, "Your Shard Drill expired after " + hoursText() + " and broke.");
            return;
        }

        Block center = event.getBlock();
        int radius = plugin.getConfig().getInt("drill.radius", 1);
        BlockFace facing = player.getFacing();
        boolean sounds = plugin.getConfig().getBoolean("drill.amethyst-sounds", true);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        if (sounds) {
            playAmethyst(center.getLocation(), rnd);
        }

        for (int[] offset : computeOffsets(facing, radius)) {
            Block target = center.getRelative(offset[0], offset[1], offset[2]);
            if (target.equals(center)) continue;
            Material type = target.getType();
            if (type == Material.AIR || type == Material.BEDROCK) continue;
            if (type == Material.SPAWNER) continue;
            if (type.getHardness() < 0) continue;
            Location where = target.getLocation();
            if (target.breakNaturally(tool) && sounds) {
                playAmethyst(where, rnd);
            }
        }

        if (sounds) {
            // one soft chime per swing at the player
            player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS,
                    0.7f, 1.0f + rnd.nextFloat() * 0.8f);
        }

        int remaining = items.consumeUse(tool);
        if (remaining == 0) {
            breakDrill(player, "Your Shard Drill ran out of uses and broke.");
            return;
        }

        long exp = items.getExpiry(tool);
        String time = exp > 0 ? ChatColor.AQUA + CustomItems.formatRemaining(exp - System.currentTimeMillis()) + " left" : "";
        String uses = remaining > 0 ? ChatColor.GRAY + "  |  " + ChatColor.WHITE + remaining + ChatColor.GRAY + " uses" : "";
        if (!time.isEmpty() || !uses.isEmpty()) {
            actionBar(player, ChatColor.LIGHT_PURPLE + "Drill: " + time + uses);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        final Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) scan(player);
        }, 40L);
    }

    /** Removes expired drills, gives old drills their first expiry, warns at 10 minutes and 1 minute left. */
    public void scan(Player player) {
        CustomItems items = plugin.getCustomItems();
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        long now = System.currentTimeMillis();

        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = contents[i];
            if (!items.isDrill(stack)) continue;

            if (items.ensureExpiry(stack)) {
                inv.setItem(i, stack);
            }
            long exp = items.getExpiry(stack);
            if (exp <= 0) continue;

            long left = exp - now;
            if (left <= 0) {
                inv.setItem(i, null);
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1f, 0.8f);
                player.sendMessage(ChatColor.RED + "Your Shard Drill expired after " + hoursText() + " and broke.");
            } else if (inWindow(left, 10 * 60_000L) || inWindow(left, 60_000L)) {
                player.sendMessage(ChatColor.YELLOW + "Your Shard Drill will break in "
                        + CustomItems.formatRemaining(left + 59_000L) + ".");
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.8f);
            }
        }
    }

    private static boolean inWindow(long left, long threshold) {
        return left <= threshold && left > threshold - SCAN_INTERVAL_MS;
    }

    private String hoursText() {
        double h = plugin.getConfig().getDouble("drill.lifetime-hours", 24.0);
        String num = h == Math.floor(h) ? String.valueOf((long) h) : String.valueOf(h);
        return num + " hours";
    }

    private void breakDrill(Player player, String message) {
        player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1f, 0.8f);
        player.sendMessage(ChatColor.RED + message);
    }

    private void playAmethyst(Location loc, ThreadLocalRandom rnd) {
        if (loc.getWorld() == null) return;
        loc.getWorld().playSound(loc, Sound.BLOCK_AMETHYST_BLOCK_BREAK, SoundCategory.BLOCKS,
                0.9f, 0.8f + rnd.nextFloat() * 0.6f);
    }

    private void actionBar(Player player, String text) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(text));
    }

    private List<int[]> computeOffsets(BlockFace facing, int radius) {
        List<int[]> offsets = new ArrayList<>();
        switch (facing) {
            case EAST:
            case WEST:
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        offsets.add(new int[]{0, dy, dz});
                    }
                }
                break;
            case NORTH:
            case SOUTH:
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        offsets.add(new int[]{dx, dy, 0});
                    }
                }
                break;
            default:
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        offsets.add(new int[]{dx, 0, dz});
                    }
                }
                break;
        }
        return offsets;
    }
}
