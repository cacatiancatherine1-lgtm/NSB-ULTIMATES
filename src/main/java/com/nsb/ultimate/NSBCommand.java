
package com.nsb.ultimate;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class NSBCommand implements CommandExecutor {

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        sender.sendMessage("§b§lNSB-ULTIMATE");
        sender.sendMessage("§7Plugin is running!");
        sender.sendMessage("§aVersion: 1.0.0");
        return true;
    }
}
