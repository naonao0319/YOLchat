package com.github.yolchat.channel;

import org.bukkit.ChatColor;

public class Channel {
    private final String id;
    private final String name;
    private final String format;
    private final double range; // -1 for global
    private final String password; // null or empty if no password
    private final boolean broadcast; // true if messages should be broadcast to Discord/Server log (standard event)

    public Channel(String id, String name, String format, double range, String password, boolean broadcast) {
        this.id = id;
        this.name = name;
        this.format = ChatColor.translateAlternateColorCodes('&', format);
        this.range = range;
        this.password = password;
        this.broadcast = broadcast;
    }
    
    // Constructor for backward compatibility
    public Channel(String id, String name, String format, double range, String password) {
        this(id, name, format, range, password, id.equals("global"));
    }

    // Constructor for backward compatibility (v1.14)
    public Channel(String id, String name, String format, double range) {
        this(id, name, format, range, null, id.equals("global"));
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getFormat() {
        return format;
    }

    public double getRange() {
        return range;
    }
    
    public String getPassword() {
        return password;
    }
    
    public boolean hasPassword() {
        return password != null && !password.isEmpty();
    }
    
    public boolean checkPassword(String input) {
        if (!hasPassword()) return true;
        return password.equals(input);
    }

    public boolean isGlobal() {
        return range < 0;
    }
    
    public boolean shouldBroadcast() {
        return broadcast;
    }
}
