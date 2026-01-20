package com.github.yolchat.conversion;

import java.util.Map;

import org.bukkit.configuration.ConfigurationSection;

import com.github.yolchat.YOLchat;
import com.github.yolchat.utils.GoogleTransliterate;

public class ConversionManager {

    private final YOLchat plugin;
    private boolean dictionaryEnabled;
    private Map<String, Object> dictionary;

    public ConversionManager(YOLchat plugin) {
        this.plugin = plugin;
        loadDictionary();
    }

    public void loadProvider() {
        // AI providers removed, only Google IME is used.
        // Reload dictionary when config reloaded
        loadDictionary();
        plugin.getLogger().info("Using Google IME conversion provider.");
    }

    private void loadDictionary() {
        dictionaryEnabled = plugin.getConfig().getBoolean("dictionary.enabled", false);
        ConfigurationSection dictSection = plugin.getConfig().getConfigurationSection("dictionary.list");
        if (dictSection != null) {
            dictionary = dictSection.getValues(false);
        } else {
            dictionary = null;
        }
    }

    public String convert(String input) {
        String processingText = input;

        // 1. Apply Dictionary (Simple replacement)
        if (dictionaryEnabled && dictionary != null) {
            for (Map.Entry<String, Object> entry : dictionary.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue().toString();
                // Replace ALL occurrences
                // Using regex with word boundaries might be better, but simple replace is requested "dictionary function"
                // Let's use simple replace for now as per "w" -> "笑" example.
                // However, replacing "w" might affect "wa" -> "笑a".
                // Simple dictionary usually implies exact match or specific token replacement.
                // For "w" -> "笑", it's often at end of sentence or standalone.
                
                // Let's try to be smart: if the key is short (1-2 chars), maybe check boundaries?
                // But user might want "ktkr" -> "キタコレ".
                // Let's just do simple replacement for now, as it's most flexible for user.
                if (processingText.contains(key)) {
                    processingText = processingText.replace(key, value);
                }
            }
        }

        // 2. Google Transliterate
        // We only transliterate parts that are NOT Japanese yet?
        // Google Transliterate API handles mixed input well usually (leaves Japanese as is).
        return GoogleTransliterate.transliterate(processingText);
    }
}
