package com.vemomsmp.shardshop;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.Locale;

/** Silk Touch spawners keep their mob type, and the mob type can't be changed with spawn eggs. */
public class SpawnerListener implements Listener {

    private final ShardShopPlugin plugin;
    private final NamespacedKey entityTypeKey;

    public SpawnerListener(ShardShopPlugin plugin) {
        this.plugin = plugin;
        this.entityTypeKey = new NamespacedKey(plugin, "spawner_entity_type");
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER || event.isCancelled()) return;

        EntityType spawnedType = EntityType.PIG;
        BlockState state = block.getState();
        if (state instanceof CreatureSpawner) {
            EntityType t = ((CreatureSpawner) state).getSpawnedType();
            if (t != null) spawnedType = t;
        }

        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        boolean silkTouch = tool.containsEnchantment(Enchantment.SILK_TOUCH);
        event.setDropItems(false);
        if (silkTouch) {
            ItemStack drop = createSpawnerItem(spawnedType);
            block.getWorld().dropItemNaturally(block.getLocation(), drop);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        Block placed = event.getBlock();
        if (placed.getType() != Material.SPAWNER) return;
        EntityType stored = readEntityType(event.getItemInHand());
        if (stored == null) return;
        BlockState state = placed.getState();
        if (state instanceof CreatureSpawner) {
            CreatureSpawner spawner = (CreatureSpawner) state;
            spawner.setSpawnedType(stored);
            spawner.update();
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        if (event.getClickedBlock().getType() != Material.SPAWNER) return;
        ItemStack item = event.getItem();
        if (item != null && item.getType().name().endsWith("_SPAWN_EGG")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "This spawner's mob type can't be changed.");
        }
    }

    private ItemStack createSpawnerItem(EntityType type) {
        ItemStack item = new ItemStack(Material.SPAWNER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String pretty = prettify(type.name());
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&e" + pretty + " Spawner"));
            meta.setLore(Arrays.asList(
                    ChatColor.GRAY + "Spawns: " + ChatColor.WHITE + pretty,
                    ChatColor.DARK_GRAY + "Mob type is locked and cannot be changed."));
            meta.getPersistentDataContainer().set(entityTypeKey, PersistentDataType.STRING, type.name());
            item.setItemMeta(meta);
        }
        return item;
    }

    private EntityType readEntityType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        String stored = meta.getPersistentDataContainer().get(entityTypeKey, PersistentDataType.STRING);
        if (stored == null) return null;
        try {
            return EntityType.valueOf(stored);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String prettify(String enumName) {
        String[] parts = enumName.toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }
}
