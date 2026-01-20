package com.github.yolchat.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import com.github.yolchat.YOLchat;
import com.github.yolchat.channel.Channel;

public class ChannelCommand implements CommandExecutor, TabCompleter {

    private final YOLchat plugin;

    public ChannelCommand(YOLchat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;
        UUID uuid = player.getUniqueId();

        if (args.length == 0) {
            // Show current channel
            Channel current = plugin.getChannelManager().getPlayerChannel(uuid);
            player.sendMessage(ChatColor.GREEN + "Current Channel: " + ChatColor.YELLOW + current.getName());
            return true;
        }

        String sub = args[0];
        
        // /ch list
        if (sub.equalsIgnoreCase("list")) {
            player.sendMessage(ChatColor.GREEN + "--- Channel List ---");
            for (Channel ch : plugin.getChannelManager().getChannels().values()) {
                String status = "";
                Channel current = plugin.getChannelManager().getPlayerChannel(uuid);
                if (current != null && current.getId().equals(ch.getId())) {
                    status = ChatColor.GREEN + " [Current]";
                }
                String lock = ch.hasPassword() ? ChatColor.GOLD + " [Locked]" : "";
                player.sendMessage(ChatColor.GOLD + ch.getName() + ChatColor.GRAY + " (" + ch.getId() + ")" + lock + status);
            }
            return true;
        }
        
        // /ch create (channel) [password]
        if (sub.equalsIgnoreCase("create")) {
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "Usage: /yc create <name> [password]");
                return true;
            }
            String name = args[1];
            // Validate name (alphanumeric only)
            if (!name.matches("^[a-zA-Z0-9]+$")) {
                 player.sendMessage(ChatColor.RED + "Channel name must be alphanumeric.");
                 return true;
            }
            
            String password = null;
            if (args.length > 2) {
                password = args[2];
            }
            
            if (plugin.getChannelManager().createChannel(name, password)) {
                player.sendMessage(ChatColor.GREEN + "Channel created: " + name + (password != null ? " (Password protected)" : ""));
                plugin.getChannelManager().setPlayerChannel(uuid, name); // Auto join
            } else {
                player.sendMessage(ChatColor.RED + "Channel already exists.");
            }
            return true;
        }
        
        // /ch remove [password]
        if (sub.equalsIgnoreCase("remove")) {
             // Remove current channel? Or specified?
             // LunaChat: /ch remove (removes CURRENT channel)
             Channel current = plugin.getChannelManager().getPlayerChannel(uuid);
             if (current == null || current.getId().equals("global")) { // Protect global
                 player.sendMessage(ChatColor.RED + "Cannot remove default channel.");
                 return true;
             }
             
             String password = null;
             if (args.length > 1) {
                 password = args[1];
             }
             
             if (plugin.getChannelManager().removeChannel(current.getId(), password)) {
                 player.sendMessage(ChatColor.GREEN + "Channel removed: " + current.getName());
                 // Player channel will fallback to default in getPlayerChannel
             } else {
                 player.sendMessage(ChatColor.RED + "Failed to remove channel. Incorrect password?");
             }
             return true;
        }

        // /ch join (channel) [password]
        if (sub.equalsIgnoreCase("join")) {
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "Usage: /yc join <channel> [password]");
                return true;
            }
            String targetName = args[1];
            
            // /ch join ! (LunaChat style: join default/global)
            if (targetName.equals("!")) {
                 targetName = "global";
            }
            
            Channel target = plugin.getChannelManager().getChannel(targetName);
            if (target == null) {
                target = plugin.getChannelManager().getChannelByAlias(targetName);
            }
            
            if (target != null) {
                // Check password
                if (target.hasPassword()) {
                    if (args.length < 3) {
                        player.sendMessage(ChatColor.RED + "This channel is password protected. Usage: /yc join <channel> <password>");
                        return true;
                    }
                    String inputPass = args[2];
                    if (!target.checkPassword(inputPass)) {
                        player.sendMessage(ChatColor.RED + "Incorrect password.");
                        return true;
                    }
                }
                
                plugin.getChannelManager().setPlayerChannel(uuid, target.getId());
                player.sendMessage(ChatColor.GREEN + "Joined channel: " + ChatColor.YELLOW + target.getName());
            } else {
                player.sendMessage(ChatColor.RED + "Channel not found: " + targetName);
            }
            return true;
        }
        
        // /ch leave
        if (sub.equalsIgnoreCase("leave")) {
            plugin.getChannelManager().setPlayerChannel(uuid, "global");
            player.sendMessage(ChatColor.GREEN + "Left channel. Joined global.");
            return true;
        }

        // Shortcut: /ch <channel_name>
        Channel target = plugin.getChannelManager().getChannel(sub);
        if (target == null) {
            target = plugin.getChannelManager().getChannelByAlias(sub);
        }

        if (target != null) {
            // Check password for shortcut join too
            if (target.hasPassword()) {
                 if (args.length < 2) {
                     player.sendMessage(ChatColor.RED + "This channel is password protected. Usage: /yc <channel> <password>");
                     return true;
                 }
                 String inputPass = args[1];
                 if (!target.checkPassword(inputPass)) {
                     player.sendMessage(ChatColor.RED + "Incorrect password.");
                     return true;
                 }
            }

            // Join Channel
            plugin.getChannelManager().setPlayerChannel(uuid, target.getId());
            player.sendMessage(ChatColor.GREEN + "Joined channel: " + ChatColor.YELLOW + target.getName());
            return true;
        }
        
        player.sendMessage(ChatColor.RED + "Unknown command or channel: " + sub);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            List<String> cmds = Arrays.asList("list", "create", "remove", "join", "leave", "on", "off");
            String input = args[0].toLowerCase();
            
            for (String cmd : cmds) {
                if (cmd.startsWith(input)) completions.add(cmd);
            }
            
            for (String chId : plugin.getChannelManager().getChannels().keySet()) {
                if (chId.toLowerCase().startsWith(input)) completions.add(chId);
            }
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("join") || args[0].equalsIgnoreCase("remove")) {
                 for (String chId : plugin.getChannelManager().getChannels().keySet()) {
                    if (chId.toLowerCase().startsWith(args[1].toLowerCase())) completions.add(chId);
                 }
            }
        }
        return completions;
    }
}
