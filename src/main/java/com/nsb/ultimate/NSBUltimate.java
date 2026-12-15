
package com.nsb.ultimate;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class NSBCommand implements CommandExecutor {

    private final NSBUltimate plugin;

    public NSBCommand(NSBUltimate plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!sender.hasPermission("nsb.admin")) {
            sender.sendMessage("§cNo permission!");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage("§aNSB-ULTIMATE reloaded!");
            return true;
        }

        sender.sendMessage("§b§lNSB-ULTIMATE");
        sender.sendMessage("§7/nsb reload");
        return true;
    }
}
