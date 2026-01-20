package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.shop.ShopManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class ShopItemsGUI extends InteractiveCustomUIPage<ShopItemsGUI.ItemData> {

    private final String categoryId;
    private final int page;

    public ShopItemsGUI(@Nonnull PlayerRef playerRef, String categoryId, int page) {
        super(playerRef, CustomPageLifetime.CanDismiss, ItemData.CODEC);
        this.categoryId = categoryId;
        this.page = page;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        ShopManager.ShopCategory cat = ShopManager.getInstance().getCategory(categoryId);
        if (cat == null) { this.close(); return; }

        builder.append("Pages/ShopList.ui");
        int totalPages = Math.max(1, cat.pages.size());

        builder.set("#HeaderTitle.Text", cat.title + " (" + LanguageManager.getRaw("gui.page-format", "%current%", page, "%total%", totalPages) + ")");

        List<ShopManager.ShopItem> items = cat.pages.getOrDefault(page, new ArrayList<>());

        for (int i = 0; i < items.size(); i++) {
            ShopManager.ShopItem item = items.get(i);
            String selector = "#ItemList[" + i + "]";

            builder.append("#ItemList", "Pages/ShopItemEntry.ui");
            builder.set(selector + " #ItemName.Text", formatName(item.material));
            builder.set(selector + " #Icon.ItemId", item.material);
            builder.set(selector + " #ActionButton.Text", LanguageManager.getRaw("gui.shop-btn"));

            if (item.buyPrice > 0) {
                String priceStr = String.format("%.2f", item.buyPrice);
                builder.set(selector + " #BuyPrice.Text", LanguageManager.getRaw("gui.shop-price-buy", "%price%", priceStr));
                builder.set(selector + " #BuyPrice.Visible", true);
            } else {
                builder.set(selector + " #BuyPrice.Visible", false);
            }

            if (item.sellPrice > 0) {
                String priceStr = String.format("%.2f", item.sellPrice);
                builder.set(selector + " #SellPrice.Text", LanguageManager.getRaw("gui.shop-price-sell", "%price%", priceStr));
                builder.set(selector + " #SellPrice.Visible", true);
            } else {
                builder.set(selector + " #SellPrice.Visible", false);
            }

            EventData data = new EventData();
            data.put("Action", "TRANSACTION");
            data.put("Material", item.material);
            data.put("Buy", String.valueOf(item.buyPrice));
            data.put("Sell", String.valueOf(item.sellPrice));

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #ActionButton", data);
        }

        builder.set("#PrevButton.Text", LanguageManager.getRaw("gui.previous"));
        builder.set("#NextButton.Text", LanguageManager.getRaw("gui.next"));
        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.back"));

        builder.set("#PrevButton.Visible", cat.pages.containsKey(page - 1));
        if (cat.pages.containsKey(page - 1)) {
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#PrevButton", EventData.of("Action", "PREV"));
        }

        builder.set("#NextButton.Visible", cat.pages.containsKey(page + 1));
        if (cat.pages.containsKey(page + 1)) {
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#NextButton", EventData.of("Action", "NEXT"));
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "BACK"));
    }

    private String formatName(String mat) {
        String[] parts = mat.split("_");
        StringBuilder sb = new StringBuilder();
        int start = parts.length > 1 ? 1 : 0;

        for (int i = start; i < parts.length; i++) {
            String part = parts[i].toLowerCase();
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0)))
                    .append(part.substring(1));
            if (i < parts.length - 1) sb.append(" ");
        }
        return sb.toString();
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull ItemData data) {
        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity == null) return;

        if ("BACK".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new ShopGUI(playerRef));
        } else if ("PREV".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new ShopItemsGUI(playerRef, categoryId, page - 1));
        } else if ("NEXT".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new ShopItemsGUI(playerRef, categoryId, page + 1));
        } else if ("TRANSACTION".equals(data.action)) {
            double buy = 0, sell = 0;
            try {
                buy = Double.parseDouble(data.buyPrice);
                sell = Double.parseDouble(data.sellPrice);
            } catch (Exception ignored) {}

            playerEntity.getPageManager().openCustomPage(ref, store,
                    new ShopTransactionGUI(playerRef, categoryId, page, data.material, buy, sell));
        }
    }

    public static class ItemData {
        public String action;
        public String material;
        public String buyPrice;
        public String sellPrice;

        public static final BuilderCodec<ItemData> CODEC = BuilderCodec.builder(ItemData.class, ItemData::new)
                .append(new KeyedCodec<String>("Action", Codec.STRING), (ItemData d, String v) -> d.action = v, (ItemData d) -> d.action).add()
                .append(new KeyedCodec<String>("Material", Codec.STRING), (ItemData d, String v) -> d.material = v, (ItemData d) -> d.material).add()
                .append(new KeyedCodec<String>("Buy", Codec.STRING), (ItemData d, String v) -> d.buyPrice = v, (ItemData d) -> d.buyPrice).add()
                .append(new KeyedCodec<String>("Sell", Codec.STRING), (ItemData d, String v) -> d.sellPrice = v, (ItemData d) -> d.sellPrice).add()
                .build();
    }
}