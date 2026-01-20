package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.Message;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;

public class LanguageManager {
    private static final LanguageManager INSTANCE = new LanguageManager();
    private final Map<String, String> messages = new HashMap<>();
    private Map<String, Object> rawData = new HashMap<>();
    private final File file = new File("XqediiCore/language.yml");
    private final Yaml yaml;

    public LanguageManager() {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);
        options.setIndent(2);
        options.setAllowUnicode(true);
        this.yaml = new Yaml(options);
    }

    public static LanguageManager getInstance() { return INSTANCE; }

    @SuppressWarnings("unchecked")
    public void load() {
        if (!file.exists()) {
            saveDefaultResource();
        }

        try {
            Map<String, Object> externalData;
            try (InputStream is = new FileInputStream(file)) {
                externalData = yaml.load(is);
                if (externalData == null) externalData = new LinkedHashMap<>();
            }

            Map<String, Object> internalData;
            try (InputStream defStream = getClass().getClassLoader().getResourceAsStream("language.yml")) {
                if (defStream != null) {
                    internalData = yaml.load(defStream);
                } else {
                    internalData = new LinkedHashMap<>();
                }
            }

            boolean changed = updateDefaults(externalData, internalData);

            if (changed) {
                saveConfig(externalData);
                System.out.println("[XqediiCore] Updated language.yml with missing keys.");
            }

            this.rawData = externalData;
            messages.clear();
            flattenMap("", externalData, messages);

            System.out.println("[XqediiCore] Loaded " + messages.size() + " messages from language.yml.");

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("[XqediiCore] Failed to load language.yml!");
        }
    }

    @SuppressWarnings("unchecked")
    private boolean updateDefaults(Map<String, Object> currentMap, Map<String, Object> defaultMap) {
        boolean changed = false;

        if (defaultMap == null) return false;

        for (Map.Entry<String, Object> entry : defaultMap.entrySet()) {
            String key = entry.getKey();
            Object defaultVal = entry.getValue();

            if (!currentMap.containsKey(key)) {
                currentMap.put(key, defaultVal);
                changed = true;
            } else {
                Object currentVal = currentMap.get(key);

                if (currentVal instanceof Map && defaultVal instanceof Map) {
                    boolean subChanged = updateDefaults((Map<String, Object>) currentVal, (Map<String, Object>) defaultVal);
                    if (subChanged) changed = true;
                }
            }
        }
        return changed;
    }

    private void saveConfig(Map<String, Object> data) {
        try (Writer writer = new FileWriter(file)) {
            yaml.dump(data, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> getStringList(String key) {
        if (rawData == null || !rawData.containsKey(key)) return Collections.emptyList();

        Object val = rawData.get(key);
        if (val instanceof List) {
            return (List<String>) val;
        }
        return Collections.singletonList(val.toString());
    }

    private void saveDefaultResource() {
        try {
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            InputStream internalStream = getClass().getClassLoader().getResourceAsStream("language.yml");
            if (internalStream != null) {
                Files.copy(internalStream, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                internalStream.close();
            } else {
                file.createNewFile();
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    @SuppressWarnings("unchecked")
    private void flattenMap(String prefix, Map<String, Object> map, Map<String, String> target) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            if (entry.getValue() instanceof Map) {
                flattenMap(key, (Map<String, Object>) entry.getValue(), target);
            } else if (entry.getValue() != null && !(entry.getValue() instanceof List)) {
                target.put(key, entry.getValue().toString());
            }
        }
    }

    public static Message getMsg(String key, Object... args) {
        return ColorUtil.colorize(getRaw(key, args));
    }

    public static String getRaw(String key, Object... args) {
        String template = INSTANCE.messages.getOrDefault(key, "Missing key: " + key);
        for (int i = 0; i < args.length; i += 2) {
            if (i + 1 < args.length) {
                template = template.replace(String.valueOf(args[i]), String.valueOf(args[i + 1]));
            }
        }
        return template;
    }
}