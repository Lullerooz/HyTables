package dev.xqedii.xqediicore.holograms;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class HologramSerializer {
    private static final String FILE_PATH = "XqediiCore/holograms.yml";
    private static final Yaml yaml;

    static {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);
        options.setIndent(2);
        yaml = new Yaml(options);
    }

    public static void saveAll() {
        Map<String, Object> root = new LinkedHashMap<>();

        for (HologramData data : HologramManager.getHolograms().values()) {
            root.put(data.getName(), data.toMap());
        }

        try {
            File file = new File(FILE_PATH);
            file.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(file)) {
                yaml.dump(root, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public static void loadAll() {
        File file = new File(FILE_PATH);
        if (!file.exists()) return;

        try (FileInputStream is = new FileInputStream(file)) {
            Object loaded = yaml.load(is);

            if (loaded instanceof Map) {
                Map<String, Object> root = (Map<String, Object>) loaded;
                for (Map.Entry<String, Object> entry : root.entrySet()) {
                    String name = entry.getKey();
                    Map<String, Object> dataMap = (Map<String, Object>) entry.getValue();

                    HologramData data = HologramData.fromMap(name, dataMap);
                    HologramManager.addHologram(data);
                }
            }
            else if (loaded instanceof java.util.List) {
                java.util.List<Map<String, Object>> list = (java.util.List<Map<String, Object>>) loaded;
                for (Map<String, Object> map : list) {
                    String name = (String) map.get("name");
                    HologramData data = HologramData.fromMap(name, map);
                    HologramManager.addHologram(data);
                }
                saveAll();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}