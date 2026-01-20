package com.github.yolchat.utils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class GoogleTransliterate {

    // Using en|ja pair which supports Romaji -> Japanese candidates
    private static final String API_URL = "http://www.google.com/transliterate?langpair=en|ja&text=";

    /**
     * Converts Romaji to Japanese using Google Transliterate API.
     * @param text The input text (Romaji).
     * @return The converted text (Japanese), or the original text if failed.
     */
    public static String transliterate(String text) {
        try {
            String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8.toString());
            URL url = new URL(API_URL + encodedText);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            if (conn.getResponseCode() != 200) {
                return text;
            }

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            return parseResponse(response.toString(), text);

        } catch (Exception e) {
            e.printStackTrace();
            return text;
        }
    }

    private static String parseResponse(String jsonResponse, String originalText) {
        try {
            // Response format for en|ja: [{"ew":"input", "hws":["candidate1", "candidate2"]}, ...]
            JsonArray root = JsonParser.parseString(jsonResponse).getAsJsonArray();
            StringBuilder result = new StringBuilder();

            for (int i = 0; i < root.size(); i++) {
                JsonObject segment = root.get(i).getAsJsonObject();
                if (segment.has("hws")) {
                    JsonArray hws = segment.get("hws").getAsJsonArray();
                    if (hws.size() > 0) {
                        result.append(hws.get(0).getAsString());
                    } else {
                         // Fallback to "ew" if hws is empty
                         if (segment.has("ew")) {
                             result.append(segment.get("ew").getAsString());
                         }
                    }
                } else {
                     // Fallback
                     if (segment.has("ew")) {
                         result.append(segment.get("ew").getAsString());
                     }
                }
            }
            return result.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return originalText; // Fallback to original text if parsing fails
        }
    }
}
