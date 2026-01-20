package dev.xqedii.xqediicore.shop;

import dev.xqedii.xqediicore.utils.DataManager;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ShopManager {
    private static final ShopManager INSTANCE = new ShopManager();
    private final File shopFolder = new File("XqediiCore/shop");
    private final Map<String, ShopCategory> categories = new ConcurrentHashMap<>();

    public static ShopManager getInstance() { return INSTANCE; }

    @SuppressWarnings("unchecked")
    public void loadShops() {
        shopFolder.mkdirs();
        categories.clear();
        Yaml yaml = new Yaml();

        File[] files = shopFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            try (FileInputStream is = new FileInputStream(file)) {
                Map<String, Object> data = yaml.load(is);
                if (data == null) continue;

                String id = file.getName().replace(".yml", "");
                String title = (String) data.getOrDefault("title", id);
                String icon = (String) data.getOrDefault("icon", "Chest");

                ShopCategory category = new ShopCategory(id, title, icon);

                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    if (entry.getKey().startsWith("page")) {
                        try {
                            int pageNum = Integer.parseInt(entry.getKey().replace("page", ""));
                            Map<String, Object> itemsMap = (Map<String, Object>) entry.getValue();

                            List<ShopItem> itemList = new ArrayList<>();
                            if (itemsMap != null) {
                                for (Map.Entry<String, Object> itemEntry : itemsMap.entrySet()) {
                                    Map<String, Object> props = (Map<String, Object>) itemEntry.getValue();
                                    String material = (String) itemEntry.getKey();

                                    double buy = ((Number) props.getOrDefault("buy", -1)).doubleValue();
                                    double sell = ((Number) props.getOrDefault("sell", -1)).doubleValue();

                                    itemList.add(new ShopItem(material, buy, sell));
                                }
                            }
                            category.pages.put(pageNum, itemList);
                        } catch (Exception e) {
                            System.err.println("Error parsing page in " + file.getName() + ": " + e.getMessage());
                        }
                    }
                }
                categories.put(id, category);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public Collection<ShopCategory> getCategories() { return categories.values(); }
    public ShopCategory getCategory(String id) { return categories.get(id); }

    public static class ShopCategory {
        public String id;
        public String title;
        public String icon;
        public Map<Integer, List<ShopItem>> pages = new HashMap<>();

        public ShopCategory(String id, String title, String icon) {
            this.id = id;
            this.title = title;
            this.icon = icon;
        }
    }

    public static class ShopItem {
        public String material;
        public double buyPrice;
        public double sellPrice;

        public ShopItem(String material, double buyPrice, double sellPrice) {
            this.material = material;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
        }
    }
}