package com.nsb.ultimate;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.*;

public final class QuickShopManager {
    private final NSBUltimate plugin;

    public QuickShopManager(NSBUltimate plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Map<String, List<Product>> categories = loadProducts();
        if (categories.isEmpty()) {
            player.sendMessage(Component.text("Quick Shop has no valid items configured."));
            return;
        }
        List<ActionButton> buttons = new ArrayList<>();
        categories.forEach((category, products) ->
                buttons.add(button(category + " (" + products.size() + ")", player,
                        () -> openCategory(player, category, products))));
        player.showDialog(createDialog("Quick Shop", "Choose a category.", buttons));
    }

    private void openCategory(Player player, String category, List<Product> products) {
        List<ActionButton> buttons = new ArrayList<>();
        for (Product product : products) {
            buttons.add(button(product.name + " - $" + money(product.price), player,
                    () -> confirm(player, product)));
        }
        player.showDialog(createDialog(category, "Select an item to buy.", buttons));
    }

    private void confirm(Player player, Product product) {
        List<ActionButton> buttons = List.of(
                button("Confirm - $" + money(product.price), player, () -> purchase(player, product)),
                button("Cancel", player, () -> open(player))
        );
        player.showDialog(createDialog("Confirm Purchase",
                product.amount + "x " + product.name + " for $" + money(product.price) + "?", buttons));
    }

    private void purchase(Player player, Product product) {
        if (!player.isOnline() || !plugin.isEnabled()) return;
        if (!hasRoom(player, product.material, product.amount)) {
            player.sendMessage(Component.text("Your inventory does not have enough space."));
            return;
        }
        EconomyAccess economy = EconomyAccess.find();
        if (economy == null) {
            player.sendMessage(Component.text(plugin.getConfig().getString(
                    "quick-shop.no-economy-message", "Vault economy is not available.")));
            return;
        }
        if (!economy.has(player, product.price)) {
            player.sendMessage(Component.text(plugin.getConfig().getString(
                    "quick-shop.insufficient-funds-message", "You do not have enough money.")));
            return;
        }
        if (!economy.withdraw(player, product.price)) {
            player.sendMessage(Component.text("Payment failed. Please try again."));
            return;
        }
        Map<Integer, org.bukkit.inventory.ItemStack> leftovers = player.getInventory().addItem(
                new org.bukkit.inventory.ItemStack(product.material, product.amount));
        if (!leftovers.isEmpty()) {
            economy.deposit(player, product.price);
            player.sendMessage(Component.text("Purchase cancelled: inventory is full."));
            return;
        }
        String message = plugin.getConfig().getString("quick-shop.purchase-message",
                "&aPurchased {amount}x {item} for {price}.");
        message = message.replace("{amount}", String.valueOf(product.amount))
                .replace("{item}", product.name).replace("{price}", money(product.price));
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
    }

    private Map<String, List<Product>> loadProducts() {
        Map<String, List<Product>> result = new LinkedHashMap<>();
        ConfigurationSection items = plugin.getConfig().getConfigurationSection("quick-shop.items");
        if (items == null) return result;
        for (String key : items.getKeys(false)) {
            ConfigurationSection section = items.getConfigurationSection(key);
            if (section == null) continue;
            Material material = Material.matchMaterial(section.getString("material", ""));
            int amount = section.getInt("amount", 1);
            double price = section.getDouble("price", 0);
            if (material == null || material.isAir() || amount < 1 || amount > 2304
                    || !Double.isFinite(price) || price <= 0) continue;
            String name = section.getString("name", key);
            String category = section.getString("category", "General");
            result.computeIfAbsent(category, ignored -> new ArrayList<>())
                    .add(new Product(material, amount, price, name));
        }
        return result;
    }

    private ActionButton button(String label, Player owner, Runnable action) {
        ClickCallback.Options options = ClickCallback.Options.builder()
                .uses(1).lifetime(Duration.ofMinutes(2)).build();
        return ActionButton.builder(LegacyComponentSerializer.legacyAmpersand().deserialize(label)).width(220)
                .action(DialogAction.customClick((response, audience) -> {
                    if (!(audience instanceof Player clicked)) return;
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (plugin.isEnabled() && clicked.isOnline()
                                && clicked.getUniqueId().equals(owner.getUniqueId())) action.run();
                    });
                }, options)).build();
    }

    private Dialog createDialog(String title, String description, List<ActionButton> buttons) {
        DialogBase base = DialogBase.builder(Component.text(title))
                .canCloseWithEscape(true).pause(false)
                .afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
                .body(List.of(DialogBody.plainMessage(Component.text(description))))
                .build();
        return Dialog.create(factory -> factory.empty().base(base)
                .type(DialogType.multiAction(buttons, null, 2)));
    }

    private boolean hasRoom(Player player, Material material, int amount) {
        int remaining = amount;
        for (org.bukkit.inventory.ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType().isAir()) remaining -= material.getMaxStackSize();
            else if (stack.getType() == material)
                remaining -= Math.max(0, stack.getMaxStackSize() - stack.getAmount());
            if (remaining <= 0) return true;
        }
        return false;
    }

    private static String money(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private record Product(Material material, int amount, double price, String name) {}

    private static final class EconomyAccess {
        private final Object provider;
        private EconomyAccess(Object provider) { this.provider = provider; }

        static EconomyAccess find() {
            try {
                Class<?> type = Class.forName("net.milkbowl.vault.economy.Economy");
                RegisteredServiceProvider<?> registration = Bukkit.getServicesManager().getRegistration(type);
                return registration == null ? null : new EconomyAccess(registration.getProvider());
            } catch (ReflectiveOperationException | RuntimeException exception) {
                return null;
            }
        }

        boolean has(OfflinePlayer player, double amount) {
            try {
                return Boolean.TRUE.equals(provider.getClass()
                        .getMethod("has", OfflinePlayer.class, double.class).invoke(provider, player, amount));
            } catch (ReflectiveOperationException exception) { return false; }
        }

        boolean withdraw(OfflinePlayer player, double amount) {
            try {
                Object response = provider.getClass()
                        .getMethod("withdrawPlayer", OfflinePlayer.class, double.class)
                        .invoke(provider, player, amount);
                return Boolean.TRUE.equals(response.getClass().getMethod("transactionSuccess").invoke(response));
            } catch (ReflectiveOperationException exception) { return false; }
        }

        void deposit(OfflinePlayer player, double amount) {
            try {
                provider.getClass().getMethod("depositPlayer", OfflinePlayer.class, double.class)
                        .invoke(provider, player, amount);
            } catch (ReflectiveOperationException ignored) { }
        }
    }
}
