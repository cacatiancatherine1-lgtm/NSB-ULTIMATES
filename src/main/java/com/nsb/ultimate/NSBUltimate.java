package com.nsb.ultimate;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class NSBUltimate extends JavaPlugin {

    private QuickShopManager quickShopManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        quickShopManager = new QuickShopManager(this);
        getServer().getPluginManager().registerEvents(quickShopManager, this);

        PluginCommand nsbCommand = getCommand("nsb");
        PluginCommand shopCommand = getCommand("shop");
        if (nsbCommand == null || shopCommand == null) {
            getLogger().severe("A command is missing from plugin.yml!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        nsbCommand.setExecutor(new NSBCommand(this));
        shopCommand.setExecutor(new QuickShopCommand(quickShopManager));
        getLogger().info("NSB-ULTIMATE enabled!");
    }

    public QuickShopManager getQuickShopManager() {
        return quickShopManager;
    }

    @Override
    public void onDisable() {
        getLogger().info("NSB-ULTIMATE disabled!");
    }
}
