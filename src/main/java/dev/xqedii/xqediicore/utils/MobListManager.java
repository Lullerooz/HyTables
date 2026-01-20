package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MobListManager {

    private static final MobListManager INSTANCE = new MobListManager();
    private final List<String> loadedMobNames = new ArrayList<>();

    public static MobListManager getInstance() {
        return INSTANCE;
    }

    public void loadMobs(JavaPlugin plugin) {
        try {
            InputStream is = plugin.getClass().getClassLoader().getResourceAsStream("mobs.txt");
            if (is == null) {
                return;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.trim().isEmpty()) loadedMobNames.add(line.trim());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<String> getMobNames() {
        return loadedMobNames;
    }

    public String matchMobName(String input) {
        for (String name : loadedMobNames) {
            if (name.equalsIgnoreCase(input)) return name;
        }
        return null;
    }

    public String findSuggestion(String input) {
        String bestMatch = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String name : loadedMobNames) {
            int dist = calculateLevenshteinDistance(input.toLowerCase(), name.toLowerCase());
            if (dist < bestDistance) {
                bestDistance = dist;
                bestMatch = name;
            }
        }
        return (bestDistance <= 3) ? bestMatch : null;
    }

    private int calculateLevenshteinDistance(String x, String y) {
        int[][] dp = new int[x.length() + 1][y.length() + 1];
        for (int i = 0; i <= x.length(); i++) {
            for (int j = 0; j <= y.length(); j++) {
                if (i == 0) dp[i][j] = j;
                else if (j == 0) dp[i][j] = i;
                else dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + (x.charAt(i - 1) == y.charAt(j - 1) ? 0 : 1));
            }
        }
        return dp[x.length()][y.length()];
    }
}