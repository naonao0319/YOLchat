package com.github.yolchat;

import java.util.Set;
import java.util.regex.Pattern;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import com.github.yolchat.channel.Channel;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;

public class ChatListener implements Listener {

    private final YOLchat plugin;
    // Regex to check if the string contains only ASCII characters.
    private static final Pattern ASCII_PATTERN = Pattern.compile("^[\\x20-\\x7E]*$");


    public ChatListener(YOLchat plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (plugin.isDefaultEnabled()) {
            plugin.setTransliterationEnabled(event.getPlayer().getUniqueId(), true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String originalMessage = event.getMessage();
        
        // Check for mcMMO Party Chat
        if (plugin.getServer().getPluginManager().isPluginEnabled("mcMMO")) {
            if (com.gmail.nossr50.api.ChatAPI.isUsingPartyChat(player) || com.gmail.nossr50.api.ChatAPI.isUsingAdminChat(player)) {
                // Let mcMMO handle it, do not interfere
                return;
            }
        }

        // 1. Check Ignore Marker
        String ignoreMarker = plugin.getIgnoreMarker();
        if (ignoreMarker != null && !ignoreMarker.isEmpty() && originalMessage.startsWith(ignoreMarker)) {
            // Remove marker, send normally (but respect channel)
            String unmaskedMessage = originalMessage.substring(ignoreMarker.length());
            sendChannelMessage(player, unmaskedMessage, false, event);
            return;
        }

        // 2. NG Word Check (Masking)
        String maskedOriginal = maskNgWords(originalMessage);
        
        // 3. Check ASCII
        if (!plugin.isTransliterationEnabled(player.getUniqueId()) || !ASCII_PATTERN.matcher(originalMessage).matches()) {
            // Not ASCII or disabled -> No Transliteration
            // Just send masked message to channel
            sendChannelMessage(player, maskedOriginal, false, event);
            return; 
        }

        // 4. Transliterate
        String converted = plugin.getConversionManager().convert(originalMessage);

        if (converted.equals(originalMessage)) {
            // Transliteration failed or same
            sendChannelMessage(player, maskedOriginal, false, event);
            return;
        }
        
        // Mask the converted message
        String maskedConverted = maskNgWords(converted);

        // 5. Send Channel Message (Transliterated)
        // We pass both original (masked) and converted (masked)
        // Ideally we should pass them separately, but sendChannelMessage will handle formatting
        
        // We need a way to pass both texts to the channel formatter.
        // Let's modify sendChannelMessage to accept converted text.
        sendChannelMessage(player, maskedOriginal, maskedConverted, event);
    }
    
    private void sendChannelMessage(Player sender, String message, boolean isTransliterated, AsyncPlayerChatEvent event) {
        sendChannelMessage(sender, message, null, event);
    }

    private void sendChannelMessage(Player sender, String original, String converted, AsyncPlayerChatEvent event) {
        Channel channel = plugin.getChannelManager().getPlayerChannel(sender.getUniqueId());
        if (channel == null) return; // Should not happen

        // Determine Recipients
        Set<Player> recipients = event.getRecipients();
        
        // Calculate recipients for manual sending
        Set<Player> manualRecipients = new java.util.HashSet<>();
        
        // Always add sender
        manualRecipients.add(sender);

        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (channel.isGlobal()) {
                manualRecipients.add(p);
            } else {
                if (p.getWorld().equals(sender.getWorld()) && p.getLocation().distance(sender.getLocation()) <= channel.getRange()) {
                    manualRecipients.add(p);
                }
            }
        }
        
        // Prepare Message Parts
        String yolFormat = plugin.getLine1Format();
        String msgPart;
        if (converted != null) {
            msgPart = yolFormat
                    .replace("%msg%", original)
                    .replace("%japanize%", converted)
                    .replace("%jp%", converted);
        } else {
            msgPart = original;
        }

        // Build Final Message for In-Game (TextComponent)
        String format = channel.getFormat();
        String finalMessage = format.replace("%player%", sender.getDisplayName())
                                   .replace("%msg%", msgPart)
                                   .replace("%original%", original)
                                   .replace("%converted%", converted != null ? converted : original);
        
        finalMessage = ChatColor.translateAlternateColorCodes('&', finalMessage);
        
        // Create Component with Click Event
        TextComponent component = new TextComponent(finalMessage);
        component.setClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, original));
        component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to copy original: " + original).create()));

        // Send to Players Manually
        for (Player p : manualRecipients) {
            p.spigot().sendMessage(component);
        }

        // Handle Event for Console and DiscordSRV
        // Only allow broadcast if channel is explicitly configured to broadcast (default: global only)
        if (channel.shouldBroadcast()) {
            // Global/Broadcast: Pass to server/DiscordSRV, but hide from in-game chat (recipients cleared)
            event.setCancelled(false);
            recipients.clear(); // No double chat for players
            
            // Set format for Console/DiscordSRV
            // Map %player% to %1$s, %msg% to %2$s
            String bukkitFormat = channel.getFormat()
                    .replace("%player%", "%1$s")
                    .replace("%msg%", "%2$s")
                    .replace("%original%", "%2$s") // Fallback
                    .replace("%converted%", "%2$s"); // Fallback
            
            event.setFormat(ChatColor.translateAlternateColorCodes('&', bukkitFormat));
            event.setMessage(msgPart);
            
        } else {
            // Local: Cancel event, log to console manually
            event.setCancelled(true);
            plugin.getServer().getConsoleSender().sendMessage(finalMessage);
        }
    }

    private String maskNgWords(String input) {
        java.util.List<String> ngWords = plugin.getNgWords();
        if (ngWords == null || ngWords.isEmpty()) {
            return input;
        }
        
        String replaceChar = plugin.getNgReplaceChar();
        String result = input;
        
        for (String ng : ngWords) {
            if (result.contains(ng)) {
                StringBuilder mask = new StringBuilder();
                for (int i = 0; i < ng.length(); i++) {
                    mask.append(replaceChar);
                }
                result = result.replace(ng, mask.toString());
            }
        }
        return result;
    }
}
