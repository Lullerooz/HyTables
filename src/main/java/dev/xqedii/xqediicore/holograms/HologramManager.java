package dev.xqedii.xqediicore.holograms;

import com.hypixel.hytale.math.vector.Vector3d;
import java.util.HashMap;
import java.util.Map;

public class HologramManager {
    private static final Map<String, HologramData> holograms = new HashMap<>();

    public static HologramData createHologram(String name, String worldName, Vector3d pos) {
        if (holograms.containsKey(name.toLowerCase())) return null;
        HologramData data = new HologramData(name, worldName, pos);
        holograms.put(name.toLowerCase(), data);
        return data;
    }

    public static HologramData getHologram(String name) {
        return holograms.get(name.toLowerCase());
    }

    public static void removeHologram(String name) {
        holograms.remove(name.toLowerCase());
    }

    public static Map<String, HologramData> getHolograms() {
        return holograms;
    }

    public static void addHologram(HologramData data) {
        holograms.put(data.getName().toLowerCase(), data);
    }

    public static void clear() {
        holograms.clear();
    }
}