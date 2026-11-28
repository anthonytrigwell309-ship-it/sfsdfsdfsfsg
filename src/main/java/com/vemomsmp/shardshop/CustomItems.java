package com.vemomsmp.shardshop;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Creates and tracks the Shard Drill and the Sell Axe. */
public class CustomItems {

    public static final String DRILL_ID = "shard_drill";
    public static final String SELL_AXE_ID = "shard_sell_axe";
    /** Old Sell Wands keep working - they now sell chests like the axe does. */
    public static final String LEGACY_SELL_WAND_ID = "shard_sell_wand";

    private static final String DRILL_DESC_1 = "Mines a 3x3 area of blocks";
    private static final String DRILL_DESC_2 = "in the direction you're digging.";
    private static final String AXE_DESC_1 = "Right-click a chest to sell";
    private static final String AXE_DESC_2 = "everything inside at shop prices.";

    private final ShardShopPlugin plugin;
    private final NamespacedKey idKey;
    private final NamespacedKey usesKey;
    private final NamespacedKey maxUsesKey;
    private final NamespacedKey expiryKey;

    public CustomItems(ShardShopPlugin plugin) {
        this.plugin = plugin;
        this.idKey = new NamespacedKey(plugin, "shardshop_item");
        this.usesKey = new NamespacedKey(plugin, "shardshop_uses_remaining");
        this.maxUsesKey = new NamespacedKey(plugin, "shardshop_max_uses");
        this.expiryKey = new NamespacedKey(plugin, "shardshop_expires_at");
    }

    // ------------------------------------------------------------------ creating items

    public ItemStack createDrill() {
        FileConfiguration cfg = plugin.getConfig();
        int maxUses = cfg.getInt("shop.drill.uses", 1000);
        Material mat = Material.matchMaterial(cfg.getString("drill.material", "NETHERITE_PICKAXE"));
        if (mat == null) mat = Material.NETHERITE_PICKAXE;

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&b&lShard Drill"));
            meta.addEnchant(Enchantment.DIG_SPEED, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
            meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, DRILL_ID);
            meta.getPersistentDataContainer().set(usesKey, PersistentDataType.INTEGER, maxUses);
            meta.getPersistentDataContainer().set(maxUsesKey, PersistentDataType.INTEGER, maxUses);
            long life = lifetimeMillis();
            if (life > 0) {
                meta.getPersistentDataContainer().set(expiryKey, PersistentDataType.LONG, System.currentTimeMillis() + life);
            }
            item.setItemMeta(meta);
        }
        applyLore(item, maxUses, maxUses, DRILL_DESC_1, DRILL_DESC_2, drillLifetimeLine());
        return item;
    }

    public ItemStack createSellAxe() {
        FileConfiguration cfg = plugin.getConfig();
        int maxUses = cfg.getInt("shop.sellaxe.uses", cfg.getInt("shop.sellwand.uses", 10000));
        Material mat = Material.matchMaterial(cfg.getString("sellaxe.material", "GOLDEN_AXE"));
        if (mat == null) mat = Material.GOLDEN_AXE;

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&6&lSell Axe"));
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
            meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, SELL_AXE_ID);
            meta.getPersistentDataContainer().set(usesKey, PersistentDataType.INTEGER, maxUses);
            meta.getPersistentDataContainer().set(maxUsesKey, PersistentDataType.INTEGER, maxUses);
            item.setItemMeta(meta);
        }
        applyLore(item, maxUses, maxUses, AXE_DESC_1, AXE_DESC_2, null);
        return item;
    }

    // ------------------------------------------------------------------ identifying items

    public boolean isDrill(ItemStack item) {
        return hasId(item, DRILL_ID);
    }

    public boolean isSellAxe(ItemStack item) {
        return hasId(item, SELL_AXE_ID);
    }

    /** True for the Sell Axe and for old Sell Wands. */
    public boolean isSellTool(ItemStack item) {
        return hasId(item, SELL_AXE_ID) || hasId(item, LEGACY_SELL_WAND_ID);
    }

    /** True for any ShardShop item (never sold from chests). */
    public boolean isShardShopItem(ItemStack item) {
        return isDrill(item) || isSellTool(item);
    }

    private boolean hasId(ItemStack item, String id) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        String stored = meta.getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        return id.equals(stored);
    }

    // ------------------------------------------------------------------ uses

    public int getUsesRemaining(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return -1;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return -1;
        Integer v = meta.getPersistentDataContainer().get(usesKey, PersistentDataType.INTEGER);
        return v == null ? -1 : v;
    }

    public int getMaxUses(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return -1;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return -1;
        Integer v = meta.getPersistentDataContainer().get(maxUsesKey, PersistentDataType.INTEGER);
        return v == null ? -1 : v;
    }

    /** Uses up one use. @return the uses left (0 = the item should break), or -1 if it has no use counter. */
    public int consumeUse(ItemStack item) {
        int remaining = getUsesRemaining(item);
        if (remaining < 0) return -1;
        int max = getMaxUses(item);
        int newRemaining = Math.max(0, remaining - 1);

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(usesKey, PersistentDataType.INTEGER, newRemaining);
            item.setItemMeta(meta);
        }
        if (isDrill(item)) {
            applyLore(item, newRemaining, max, DRILL_DESC_1, DRILL_DESC_2, drillLifetimeLine());
        } else if (isSellTool(item)) {
            applyLore(item, newRemaining, max, AXE_DESC_1, AXE_DESC_2, null);
        }
        return newRemaining;
    }

    private void applyLore(ItemStack item, int uses, int max, String descLine1, String descLine2, String extraLine) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + descLine1);
        lore.add(ChatColor.GRAY + descLine2);
        lore.add("");
        lore.add(ChatColor.DARK_GRAY + "Uses: " + ChatColor.WHITE + uses + ChatColor.DARK_GRAY + "/" + ChatColor.WHITE + max);
        if (extraLine != null) lore.add(extraLine);
        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    // ------------------------------------------------------------------ drill lifetime

    /** Drill lifetime in milliseconds, 0 = never expires. */
    public long lifetimeMillis() {
        double hours = plugin.getConfig().getDouble("drill.lifetime-hours", 24.0);
        return hours <= 0 ? 0L : (long) (hours * 3_600_000L);
    }

    private String drillLifetimeLine() {
        double hours = plugin.getConfig().getDouble("drill.lifetime-hours", 24.0);
        if (hours <= 0) return null;
        String h = hours == Math.floor(hours) ? String.valueOf((long) hours) : String.valueOf(hours);
        return ChatColor.DARK_GRAY + "Lasts: " + ChatColor.WHITE + h + " hours " + ChatColor.DARK_GRAY + "from purchase";
    }

    /** Epoch millis when the drill expires, or -1 if it has no expiry. */
    public long getExpiry(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return -1L;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return -1L;
        Long v = meta.getPersistentDataContainer().get(expiryKey, PersistentDataType.LONG);
        return v == null ? -1L : v;
    }

    /**
     * Drills bought before the 24-hour rule have no expiry yet: the first time one is seen
     * it gets a fresh one. @return true if a new expiry was stamped on the item.
     */
    public boolean ensureExpiry(ItemStack drill) {
        long life = lifetimeMillis();
        if (life <= 0 || getExpiry(drill) > 0) return false;
        ItemMeta meta = drill.getItemMeta();
        if (meta == null) return false;
        meta.getPersistentDataContainer().set(expiryKey, PersistentDataType.LONG, System.currentTimeMillis() + life);
        drill.setItemMeta(meta);
        return true;
    }

    public boolean isExpired(ItemStack drill) {
        long exp = getExpiry(drill);
        return exp > 0 && System.currentTimeMillis() >= exp;
    }

    public static String formatRemaining(long millis) {
        long totalMinutes = Math.max(0, millis) / 60_000L;
        long h = totalMinutes / 60;
        long m = totalMinutes % 60;
        return h > 0 ? h + "h " + m + "m" : m + "m";
    }
}
