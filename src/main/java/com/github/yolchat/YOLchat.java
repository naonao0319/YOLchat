package com.github.yolchat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public class YOLchat extends JavaPlugin implements CommandExecutor {

    private final Set<UUID> enabledPlayers = new HashSet<>();
    private static YOLchat instance;
    private com.github.yolchat.conversion.ConversionManager conversionManager;
    private com.github.yolchat.channel.ChannelManager channelManager;

    @Override
    public void onEnable() {
        instance = this;
        
        // Save default config
        saveDefaultConfig();
        
        // Initialize Managers
        conversionManager = new com.github.yolchat.conversion.ConversionManager(this);
        channelManager = new com.github.yolchat.channel.ChannelManager(this);
        
        // Register commands
        com.github.yolchat.command.ChannelCommand channelCmd = new com.github.yolchat.command.ChannelCommand(this);
        getCommand("yolchat").setExecutor(channelCmd);
        getCommand("yolchat").setTabCompleter(channelCmd);
        // getCommand("channel").setExecutor(channelCmd); // Removed /ch as requested, merged into /yc
        
        // Register listeners
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        
        getLogger().info("YOLchat has been enabled!");
    }
    
    public com.github.yolchat.conversion.ConversionManager getConversionManager() {
        return conversionManager;
    }
    
    public com.github.yolchat.channel.ChannelManager getChannelManager() {
        return channelManager;
    }
    
    @Override
    public void onDisable() {
        getLogger().info("YOLchat has been disabled!");
    }

    public static YOLchat getInstance() {
        return instance;
    }

    public boolean isDefaultEnabled() {
        return getConfig().getBoolean("japanize.default-enabled", false);
    }
    
    public String getIgnoreMarker() {
        return getConfig().getString("japanize.none-japanize-marker", "!");
    }
    
    public int getDisplayLines() {
        return getConfig().getInt("japanize.display-lines", 1);
    }
    
    public String getLine1Format() {
        return getConfig().getString("japanize.line1-format", "%msg% §e(%japanize%)");
    }
    
    public String getLine2Format() {
        return getConfig().getString("japanize.line2-format", "§6[JP] %japanize%");
    }
    
    public java.util.List<String> getNgWords() {
        return getConfig().getStringList("ngword.list");
    }
    
    public String getNgReplaceChar() {
        return getConfig().getString("ngword.replace-char", "*");
    }
    
    // Deprecated but kept for compatibility if needed (not used in new Listener)
    public String getChatFormat() {
        return getLine1Format();
    }

    public boolean isTransliterationEnabled(UUID playerId) {
        return enabledPlayers.contains(playerId);
    }

    public void setTransliterationEnabled(UUID playerId, boolean enabled) {
        if (enabled) {
            enabledPlayers.add(playerId);
        } else {
            enabledPlayers.remove(playerId);
        }
    }

    // Old command handler removed, logic moved to ChannelCommand
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        return false;
    }
}
