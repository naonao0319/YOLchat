package com.github.yolchat;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class YOLchatTabCompleter implements TabCompleter {

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            List<String> options = new ArrayList<>(Arrays.asList("on", "off"));
            
            if (sender.hasPermission("yolchat.reload")) {
                options.add("reload");
            }
            
            StringUtil.copyPartialMatches(args[0], options, completions);
            return completions;
        }
        return new ArrayList<>();
    }
}
