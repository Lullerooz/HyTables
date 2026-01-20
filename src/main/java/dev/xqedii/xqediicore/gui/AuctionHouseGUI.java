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
import dev.xqedii.xqediicore.utils.AuctionManager;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AuctionHouseGUI extends InteractiveCustomUIPage<AuctionHouseGUI.AHData> {

    public enum SortMode {
        NEWEST, OLDEST, LOWEST_PRICE, HIGHEST_PRICE;

        public SortMode next() {
            int idx = this.ordinal() + 1;
            if (idx >= values().length) idx = 0;
            return values()[idx];
        }

        public String getDisplayName() {
            switch(this) {
                case NEWEST: return LanguageManager.getRaw("auction.sort.newest");
                case OLDEST: return LanguageManager.getRaw("auction.sort.oldest");
                case LOWEST_PRICE: return LanguageManager.getRaw("auction.sort.price-low");
                case HIGHEST_PRICE: return LanguageManager.getRaw("auction.sort.price-high");
                default: return "Unknown";
            }
        }
    }

    private final int page;
    private final boolean myItemsMode;
    private final SortMode sortMode;

    public AuctionHouseGUI(@Nonnull PlayerRef playerRef, int page, boolean myItemsMode, SortMode sortMode) {
        super(playerRef, CustomPageLifetime.CanDismiss, AHData.CODEC);
        this.page = page;
        this.myItemsMode = myItemsMode;
        this.sortMode = sortMode;
    }

    public AuctionHouseGUI(@Nonnull PlayerRef playerRef, int page, boolean myItemsMode) {
        this(playerRef, page, myItemsMode, SortMode.NEWEST);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        builder.append("Pages/AuctionHouse.ui");

        List<DataManager.AuctionItem> allAuctions = new ArrayList<>(DataManager.getInstance().auctions.values());

        if (myItemsMode) {
            String myUuid = playerRef.getUuid().toString();
            allAuctions = allAuctions.stream()
                    .filter(a -> a.sellerUuid.equals(myUuid))
                    .collect(Collectors.toList());
        }

        switch (sortMode) {
            case NEWEST: allAuctions.sort(Comparator.comparingLong((DataManager.AuctionItem a) -> a.timestamp).reversed()); break;
            case OLDEST: allAuctions.sort(Comparator.comparingLong((DataManager.AuctionItem a) -> a.timestamp)); break;
            case LOWEST_PRICE: allAuctions.sort(Comparator.comparingDouble((DataManager.AuctionItem a) -> a.price)); break;
            case HIGHEST_PRICE: allAuctions.sort(Comparator.comparingDouble((DataManager.AuctionItem a) -> a.price).reversed()); break;
        }

        int itemsPerRow = 8;
        int itemsPerPage = itemsPerRow * 4;

        int totalItems = allAuctions.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / itemsPerPage));
        int currentPage = Math.max(1, Math.min(page, totalPages));

        int startIndex = (currentPage - 1) * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, totalItems);

        String baseTitle = myItemsMode ? LanguageManager.getRaw("auction.gui-title-my-items") : LanguageManager.getRaw("auction.gui-title-main");
        String fullTitle = LanguageManager.getRaw("auction.gui-title-page", "%title%", baseTitle, "%current%", currentPage, "%total%", totalPages);

        builder.set("#HeaderTitle.Text", fullTitle);

        builder.clear("#ItemRows");

        int rowIndex = 0;
        int cardsInCurrentRow = 0;

        for (int i = startIndex; i < endIndex; i++) {
            DataManager.AuctionItem item = allAuctions.get(i);

            if (cardsInCurrentRow == 0) {
                builder.appendInline("#ItemRows", "Group { LayoutMode: Left; Anchor: (Height: 145); }");
            }

            String currentRowSelector = "#ItemRows[" + rowIndex + "]";
            builder.append(currentRowSelector, "Pages/AuctionEntry.ui");

            String cardSelector = currentRowSelector + "[" + cardsInCurrentRow + "]";
            String btnSelector = cardSelector + " #IconButton";

            String itemName = AuctionManager.getInstance().formatName(item.item.material);

            String priceStr = String.format("%.2f", item.price);
            String tooltip;

            if (myItemsMode) {
                tooltip = LanguageManager.getRaw("auction.tooltip.my-items",
                        "%item%", itemName,
                        "%price%", priceStr,
                        "%seller%", item.sellerName
                );
            } else {
                tooltip = LanguageManager.getRaw("auction.tooltip.buying",
                        "%item%", itemName,
                        "%price%", priceStr,
                        "%seller%", item.sellerName
                );
            }

            builder.set(btnSelector + ".TooltipText", ColorUtil.toLegacyString(tooltip));

            builder.set(btnSelector + " #Icon.ItemId", item.item.material);
            builder.set(btnSelector + " #Amount.Text", "x" + item.item.amount);

            EventData data = new EventData();
            data.put("Action", "CLICK_ITEM");
            data.put("AuctionId", item.id);
            data.put("BtnId", btnSelector);

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, btnSelector, data);

            if (++cardsInCurrentRow >= itemsPerRow) {
                cardsInCurrentRow = 0;
                rowIndex++;
            }
        }

        builder.set("#PrevButton.Text", LanguageManager.getRaw("gui.previous"));
        builder.set("#PrevButton.Visible", true);
        builder.set("#PrevButton.Disabled", currentPage <= 1);
        if (currentPage > 1) {
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#PrevButton", EventData.of("Action", "PREV"));
        }

        builder.set("#NextButton.Text", LanguageManager.getRaw("gui.next"));
        builder.set("#NextButton.Visible", true);
        builder.set("#NextButton.Disabled", currentPage >= totalPages);
        if (currentPage < totalPages) {
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#NextButton", EventData.of("Action", "NEXT"));
        }

        builder.set("#MyItemsButton.Text", myItemsMode ? LanguageManager.getRaw("auction.btn-all-auctions") : LanguageManager.getRaw("auction.btn-my-items"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#MyItemsButton", EventData.of("Action", "TOGGLE_MODE"));

        builder.set("#SortButton.Text", sortMode.getDisplayName());
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#SortButton", EventData.of("Action", "SORT"));

        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "CLOSE"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull AHData data) {
        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity == null) return;

        if ("CLOSE".equals(data.action)) {
            this.close();
        } else if ("PREV".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(playerRef, page - 1, myItemsMode, sortMode));
        } else if ("NEXT".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(playerRef, page + 1, myItemsMode, sortMode));
        } else if ("TOGGLE_MODE".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(playerRef, 1, !myItemsMode, sortMode));
        } else if ("SORT".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(playerRef, 1, myItemsMode, sortMode.next()));
        } else if ("CLICK_ITEM".equals(data.action)) {
            DataManager.AuctionItem item = DataManager.getInstance().auctions.get(data.auctionId);

            if (item == null) {
                playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(playerRef, page, myItemsMode, sortMode));
                playerRef.sendMessage(LanguageManager.getMsg("auction.not-found"));
                return;
            }

            if (myItemsMode) {
                com.hypixel.hytale.server.core.inventory.ItemStack stack = new com.hypixel.hytale.server.core.inventory.ItemStack(item.item.material, item.item.amount);

                if (AuctionManager.getInstance().canAdd(playerEntity.getInventory().getCombinedHotbarFirst(), stack)) {
                    DataManager.getInstance().removeAuction(item.id);
                    playerEntity.getInventory().getCombinedHotbarFirst().addItemStack(stack);
                    playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(playerRef, page, myItemsMode, sortMode));
                    playerRef.sendMessage(LanguageManager.getMsg("auction.cancelled"));
                } else {
                    resetButtonLoading(data.btnId);
                    playerRef.sendMessage(LanguageManager.getMsg("auction.inventory-full"));
                }
            } else {
                if (item.sellerUuid.equals(playerRef.getUuid().toString())) {
                    resetButtonLoading(data.btnId);
                    playerRef.sendMessage(LanguageManager.getMsg("auction.self-buy-error"));
                    return;
                }
                playerEntity.getPageManager().openCustomPage(ref, store, new AuctionConfirmGUI(playerRef, item.id));
            }
        }
    }

    private void resetButtonLoading(String btnId) {
        if (btnId != null && !btnId.isEmpty()) {
            UICommandBuilder builder = new UICommandBuilder();
            builder.set(btnId + ".Disabled", false);
            this.sendUpdate(builder);
        }
    }

    public static class AHData {
        public String action;
        public String auctionId;
        public String btnId;

        public static final BuilderCodec<AHData> CODEC = BuilderCodec.builder(AHData.class, AHData::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add()
                .append(new KeyedCodec<>("AuctionId", Codec.STRING), (d, v) -> d.auctionId = v, d -> d.auctionId).add()
                .append(new KeyedCodec<>("BtnId", Codec.STRING), (d, v) -> d.btnId = v, d -> d.btnId).add()
                .build();
    }
}