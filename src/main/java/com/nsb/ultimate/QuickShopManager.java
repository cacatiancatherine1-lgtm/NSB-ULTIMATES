package com.nsb.ultimate;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class QuickShopManager implements Listener {

    private final NSBUltimate plugin;

    public QuickShopManager(NSBUltimate plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        int size = plugin.getConfig().getInt("quick-shop.size", 54);
        size = Math.max(9, Math.min(54, size));
        size -= size % 9;

        String title = color(plugin.getConfig().getString("quick-shop.title", "&8Quick Shop"));
        ShopHolder holder = new ShopHolder();
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.inventory = inventory;

        ConfigurationSection items = plugin.getConfig().getConfigurationSection("quick-shop.items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection item = items.getConfigurationSection(key);
                if (item == null) continue;

                Material material = Material.matchMaterial(item.getString("material", ""));
                int slot = item.getInt("slot", -1);
                int amount = Math.max(1, item.getInt("amount", 1));
                if (material == null || slot < 0 || slot >= size) continue;

                ItemStack display = new ItemStack(material, Math.min(amount, material.getMaxStackSize()));
                ItemMeta meta = display.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(color(item.getString("name", "&f" + key)));
                    List<String> lore = new ArrayList<>();
                    for (String line : item.getStringList("lore")) lore.add(color(line));
                    meta.setLore(lore);
                    display.setItemMeta(meta);
                }
                inventory.setItem(slot, display);
                holder.products.put(slot, new Product(material, amount,
                        item.getDouble("price", 0.0), item.getString("name", key)));
            }
        }

        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof ShopHolder holder)) return;

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getInventory()) return;

        Product product = holder.products.get(event.getSlot());
        if (product == null) return;

        if (product.price <= 0.0) {
            player.sendMessage(color("&cThis item has an invalid price."));
            return;
        }

        if (!hasRoom(player, product.material, product.amount)) {
            player.sendMessage(color("&cYour inventory does not have enough space."));
            return;
        }

        EconomyAccess economy = EconomyAccess.find();
        if (economy == null) {
            player.sendMessage(color(plugin.getConfig().getString(
                    "quick-shop.no-economy-message",
                    "&cShop requires Vault and a compatible economy plugin.")));
            return;
        }

        if (!economy.has(player, product.price)) {
            player.sendMessage(color(plugin.getConfig().getString(
                    "quick-shop.insufficient-funds-message", "&cYou do not have enough money.")));
            return;
        }

        if (!economy.withdraw(player, product.price)) {
            player.sendMessage(color("&cPayment failed. Please try again."));
            return;
        }

        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(
                new ItemStack(product.material, product.amount));
        if (!leftovers.isEmpty()) {
            economy.deposit(player, product.price);
            player.sendMessage(color("&cPurchase cancelled: inventory is full."));
            return;
        }

        String message = plugin.getConfig().getString(
                "quick-shop.purchase-message", "&aPurchased {amount}x {item} for {price}.");
        message = message.replace("{amount}", String.valueOf(product.amount))
                .replace("{item}", product.displayName)
                .replace("{price}", String.format(java.util.Locale.US, "%.2f", product.price));
        player.sendMessage(color(message));
    }

    private boolean hasRoom(Player player, Material material, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType().isAir()) {
                remaining -= material.getMaxStackSize();
            } else if (stack.isSimilar(new ItemStack(material))) {
                remaining -= Math.max(0, stack.getMaxStackSize() - stack.getAmount());
            }
            if (remaining <= 0) return true;
        }
        return remaining <= 0;
    }

    private static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    private static final class ShopHolder implements InventoryHolder {
        private Inventory inventory;
        private final Map<Integer, Product> products = new HashMap<>();
        @Override public Inventory getInventory() { return inventory; }
    }

    private record Product(Material material, int amount, double price, String displayName) {}

    private static final class EconomyAccess {
        private final Object provider;
        private final Class<?> offlinePlayerClass;

        private EconomyAccess(Object provider, Class<?> offlinePlayerClass) {
            this.provider = provider;
            this.offlinePlayerClass = offlinePlayerClass;
        }

        static EconomyAccess find() {
            try {
                Class<?> economyClass = Class.forName("net.milkbowl.vault.economy.Economy");
                RegisteredServiceProvider<?> registration = Bukkit.getServicesManager().getRegistration(economyClass);
                if (registration == null) return null;
                return new EconomyAccess(registration.getProvider(), OfflinePlayer.class);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                return null;
            }
        }

        boolean has(Player player, double amount) {
            try {
                Method method = provider.getClass().getMethod("has", offlinePlayerClass, double.class);
                return (boolean) method.invoke(provider, player, amount);
            } catch (ReflectiveOperationException exception) {
                return false;
            }
        }

        boolean withdraw(Player player, double amount) {
            try {
                Object response = provider.getClass()
                        .getMethod("withdrawPlayer", offlinePlayerClass, double.class)
                        .invoke(provider, player, amount);
                return (boolean) response.getClass().getMethod("transactionSuccess").invoke(response);
            } catch (ReflectiveOperationException exception) {
                return false;
            }
        }

        void deposit(Player player, double amount) {
            try {
                provider.getClass()
                        .getMethod("depositPlayer", offlinePlayerClass, double.class)
                        .invoke(provider, player, amount);
            } catch (ReflectiveOperationException ignored) {
            }
        }
    }
}
