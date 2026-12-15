
package com.nsb.ultimate;

import org.bukkit.plugin.java.JavaPlugin;

public final class NSBUltimate extends JavaPlugin {

    @Override
    public void onEnable() {
        getCommand("nsb").setExecutor(new NSBCommand());

        getLogger().info("NSB-ULTIMATE enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("NSB-ULTIMATE disabled!");
    }
}
