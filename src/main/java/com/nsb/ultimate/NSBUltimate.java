
package com.nsb.ultimate;

import org.bukkit.plugin.java.JavaPlugin;

public final class NSBUltimate extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("NSB-ULTIMATE has been enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("NSB-ULTIMATE has been disabled!");
    }
}
