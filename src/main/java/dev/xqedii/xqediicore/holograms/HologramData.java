package dev.xqedii.xqediicore.holograms;

import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HologramData {
    private final String name;
    public List<String> textLines;
    private Vector3d position;
    private Vector3f rotation;
    private final String worldName;
    private String color;
    public List<UUID> entityUuids;

    public HologramData(String name, String worldName, Vector3d position) {
        this.name = name;
        this.worldName = worldName;
        this.position = new Vector3d(position.x, position.y, position.z);
        this.rotation = new Vector3f(0, 0, 0);
        this.textLines = new ArrayList<>();
        this.entityUuids = new ArrayList<>();
    }

    public String getName() { return name; }

    public Vector3d getPosition() { return new Vector3d(position.x, position.y, position.z); }

    public void setPosition(Vector3d position) {
        this.position = new Vector3d(position.x, position.y, position.z);
    }

    public Vector3f getRotation() { return rotation; }
    public String getWorldName() { return worldName; }

    public void setColor(String color) { this.color = color; }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("world", worldName);

        Map<String, Double> posMap = new HashMap<>();
        posMap.put("x", position.x);
        posMap.put("y", position.y);
        posMap.put("z", position.z);
        map.put("position", posMap);

        map.put("color", color);
        map.put("lines", textLines);

        return map;
    }

    @SuppressWarnings("unchecked")
    public static HologramData fromMap(String name, Map<String, Object> map) {
        String world = (String) map.getOrDefault("world", "default");

        double x = 0, y = 0, z = 0;

        if (map.containsKey("position") && map.get("position") instanceof Map) {
            Map<String, Object> posMap = (Map<String, Object>) map.get("position");
            x = getDoubleSafe(posMap, "x");
            y = getDoubleSafe(posMap, "y");
            z = getDoubleSafe(posMap, "z");
        }
        else {
            x = getDoubleSafe(map, "x");
            y = getDoubleSafe(map, "y");
            z = getDoubleSafe(map, "z");
        }

        HologramData holo = new HologramData(name, world, new Vector3d(x, y, z));

        if (map.containsKey("color")) {
            holo.color = (String) map.get("color");
        }

        if (map.containsKey("lines")) {
            holo.textLines = (List<String>) map.get("lines");
        }

        return holo;
    }

    private static double getDoubleSafe(Map<String, Object> map, String key) {
        if (map == null || !map.containsKey(key)) return 0.0;
        Object val = map.get(key);
        if (val instanceof Number) {
            return ((Number) val).doubleValue();
        }
        return 0.0;
    }
}