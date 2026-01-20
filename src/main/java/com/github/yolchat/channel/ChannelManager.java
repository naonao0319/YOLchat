package com.github.yolchat.channel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.configuration.ConfigurationSection;

import com.github.yolchat.YOLchat;

public class ChannelManager {

    private final YOLchat plugin;
    private final Map<String, Channel> channels = new HashMap<>();
    private final Map<UUID, String> playerChannels = new HashMap<>();
    private String defaultChannelId;

    public ChannelManager(YOLchat plugin) {
        this.plugin = plugin;
        loadChannels();
    }

    public void loadChannels() {
        channels.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("channels");
        
        if (section == null) {
            // Setup defaults if not present
            createDefaultChannels();
            section = plugin.getConfig().getConfigurationSection("channels");
        }

        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection chSec = section.getConfigurationSection(key);
                if (chSec != null) {
                    String name = chSec.getString("name", key);
                    String format = chSec.getString("format", "<%player%> %msg%");
                    double range = chSec.getDouble("range", -1);
                    String password = chSec.getString("password", null);
                    
                    Channel channel = new Channel(key, name, format, range, password);
                    channels.put(key, channel);
                }
            }
        }
        
        defaultChannelId = plugin.getConfig().getString("default-channel", "global");
        if (!channels.containsKey(defaultChannelId) && !channels.isEmpty()) {
            defaultChannelId = channels.keySet().iterator().next();
        }
        
        // Load player states (simple implementation: load from a separate config or just memory)
        // For now, let's just keep it in memory. 
        // If persistence is needed, we should add a player data file.
        // User asked "チャンネル参加状態の保存（ConfigまたはJSON）"
        loadPlayerStates();
    }

    private void loadPlayerStates() {
        // Simple implementation using config "player-data" section
        // Ideally this should be in a separate file, but config.yml is fine for small servers.
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("player-data");
        if (section != null) {
            for (String uuidStr : section.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    String chId = section.getString(uuidStr);
                    if (channels.containsKey(chId)) {
                        playerChannels.put(uuid, chId);
                    }
                } catch (IllegalArgumentException e) {
                    // Ignore invalid UUIDs
                }
            }
        }
    }

    private void savePlayerState(UUID playerId, String channelId) {
        // Save to config immediately
        plugin.getConfig().set("player-data." + playerId.toString(), channelId);
        plugin.saveConfig();
    }

    private void createDefaultChannels() {
        // This is handled by saving default config
    }

    public Channel getChannel(String id) {
        return channels.get(id);
    }
    
    public Channel getChannelByAlias(String alias) {
        // Simple alias check (matches ID or Name)
        if (channels.containsKey(alias)) return channels.get(alias);
        for (Channel ch : channels.values()) {
            if (ch.getName().equalsIgnoreCase(alias)) return ch;
        }
        return null;
    }

    public Channel getPlayerChannel(UUID playerId) {
        String chId = playerChannels.getOrDefault(playerId, defaultChannelId);
        // Fallback if channel was deleted
        if (!channels.containsKey(chId)) {
            chId = defaultChannelId;
            playerChannels.put(playerId, chId);
            savePlayerState(playerId, chId); // Update saved state
        }
        return channels.getOrDefault(chId, channels.get(defaultChannelId));
    }

    public void setPlayerChannel(UUID playerId, String channelId) {
        if (channels.containsKey(channelId)) {
            playerChannels.put(playerId, channelId);
            savePlayerState(playerId, channelId);
        }
    }
    
    public Map<String, Channel> getChannels() {
        return channels;
    }
    
    public boolean createChannel(String name, String password) {
        if (channels.containsKey(name)) {
            return false;
        }
        
        // Save to config
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("channels");
        if (section == null) {
            section = plugin.getConfig().createSection("channels");
        }
        
        ConfigurationSection chSec = section.createSection(name);
        chSec.set("name", name);
        // Default format for new channels
        chSec.set("format", "&7[&b" + name + "&7] &r<%player%> %msg%");
        chSec.set("range", -1); // Global by default for now
        chSec.set("broadcast", false); // New channels do not broadcast to Discord by default
        if (password != null && !password.isEmpty()) {
            chSec.set("password", password);
        }
        
        plugin.saveConfig();
        
        // Reload to update memory
        loadChannels();
        return true;
    }
    
    public boolean removeChannel(String name, String password) {
        if (!channels.containsKey(name)) {
            return false;
        }
        
        // Cannot delete default channel
        if (name.equals(defaultChannelId)) {
            return false;
        }
        
        Channel channel = channels.get(name);
        // If channel has password, require it for deletion unless OP (handled in command)
        // Actually, logic for OP override should be in Command, here we just check password if provided
        // Or we can rely on caller to check permission/password.
        
        // Let's implement strict check here: if password provided, it must match.
        // If channel has password and input is null, fail.
        if (channel.hasPassword()) {
            if (password == null || !channel.checkPassword(password)) {
                return false;
            }
        }
        
        plugin.getConfig().set("channels." + name, null);
        plugin.saveConfig();
        
        // Reload
        loadChannels();
        return true;
    }
}
