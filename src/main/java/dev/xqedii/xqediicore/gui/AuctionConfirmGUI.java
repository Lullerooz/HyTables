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
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;

public class AuctionConfirmGUI extends InteractiveCustomUIPage<AuctionConfirmGUI.ConfirmData> {

    private final String auctionId;

    public AuctionConfirmGUI(@Nonnull PlayerRef playerRef, String auctionId) {
        super(playerRef, CustomPageLifetime.CanDismiss, ConfirmData.CODEC);
        this.auctionId = auctionId;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        DataManager.AuctionItem item = DataManager.getInstance().auctions.get(auctionId);

        if (item == null) {
            this.close();
            playerRef.sendMessage(LanguageManager.getMsg("auction.not-found"));
            return;
        }

        builder.append("Pages/AuctionConfirm.ui");

        builder.set("#ItemIcon.ItemId", item.item.material);
        builder.set("#HeaderTitle.Text", LanguageManager.getRaw("auction.confirm-gui.title"));

        String itemName = AuctionManager.getInstance().formatName(item.item.material);
        String priceStr = String.format("%.2f", item.price);

        builder.set("#ItemName.Text", LanguageManager.getRaw("auction.confirm-gui.lbl-item", "%item%", itemName));
        builder.set("#Amount.Text", LanguageManager.getRaw("auction.confirm-gui.lbl-amount", "%amount%", item.item.amount));
        builder.set("#Price.Text", LanguageManager.getRaw("auction.confirm-gui.lbl-price", "%price%", priceStr));
        builder.set("#Seller.Text", LanguageManager.getRaw("auction.confirm-gui.lbl-seller", "%seller%", item.sellerName));

        builder.set("#ConfirmButton.Text", LanguageManager.getRaw("auction.confirm-gui.btn-buy"));
        builder.set("#CancelButton.Text", LanguageManager.getRaw("auction.confirm-gui.btn-cancel"));

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ConfirmButton", EventData.of("Action", "BUY"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CancelButton", EventData.of("Action", "CANCEL"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull ConfirmData data) {
        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity == null) return;

        if ("CANCEL".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(playerRef, 1, false));
        } else if ("BUY".equals(data.action)) {
            AuctionManager.BuyResult result = AuctionManager.getInstance().buyItem(playerRef, playerEntity, auctionId);

            switch (result) {
                case SUCCESS:
                    playerRef.sendMessage(LanguageManager.getMsg("auction.buy-success"));
                    this.close();
                    break;
                case NO_MONEY:
                    playerRef.sendMessage(LanguageManager.getMsg("auction.insufficient-funds"));
                    this.close();
                    break;
                case ALREADY_SOLD:
                    playerRef.sendMessage(LanguageManager.getMsg("auction.not-found"));
                    this.close();
                    break;
                case SELF_BUY:
                    playerRef.sendMessage(LanguageManager.getMsg("auction.self-buy-error"));
                    this.close();
                    break;
                case INVENTORY_FULL:
                    playerRef.sendMessage(LanguageManager.getMsg("auction.inventory-full"));
                    this.close();
                    break;
            }
        }
    }

    public static class ConfirmData {
        public String action;
        public static final BuilderCodec<ConfirmData> CODEC = BuilderCodec.builder(ConfirmData.class, ConfirmData::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add()
                .build();
    }
}