package com.nsb.ultimate;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class NSBUltimate extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();

        PluginCommand nsbCommand = getCommand("nsb");
        if (nsbCommand == null) {
            getLogger().severe("Command 'nsb' is missing from plugin.yml!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        nsbCommand.setExecutor(new NSBCommand(this));
        getLogger().info("NSB-ULTIMATE enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("NSB-ULTIMATE disabled!");
    }
}
