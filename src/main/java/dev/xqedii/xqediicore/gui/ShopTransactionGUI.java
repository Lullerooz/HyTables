package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import com.hypixel.hytale.server.core.console.ConsoleSender;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.console.ConsoleSender;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;

public class ShopTransactionGUI extends InteractiveCustomUIPage<ShopTransactionGUI.TransData> {

    private final String categoryId;
    private final int sourcePage;

    private final String material;
    private final double buyPrice;
    private final double sellPrice;
    private int amount = 1;

    public ShopTransactionGUI(@Nonnull PlayerRef playerRef, String categoryId, int sourcePage, String material, double buyPrice, double sellPrice) {
        super(playerRef, CustomPageLifetime.CanDismiss, TransData.CODEC);
        this.categoryId = categoryId;
        this.sourcePage = sourcePage;
        this.material = material;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        builder.append("Pages/ShopTransaction.ui");

        builder.set("#HeaderTitle.Text", formatName(material));
        builder.set("#ItemIcon.ItemId", material);

        refreshUI(builder, false);

        bindAmountBtn(eventBuilder, "#BtnMinus1", -1);
        bindAmountBtn(eventBuilder, "#BtnMinus16", -16);
        bindAmountBtn(eventBuilder, "#BtnMinus32", -32);
        bindAmountBtn(eventBuilder, "#BtnPlus1", 1);
        bindAmountBtn(eventBuilder, "#BtnPlus16", 16);
        bindAmountBtn(eventBuilder, "#BtnPlus32", 32);

        builder.set("#BuyButton.Text", LanguageManager.getRaw("gui.buy"));
        builder.set("#SellButton.Text", LanguageManager.getRaw("gui.sell"));
        builder.set("#CancelButton.Text", LanguageManager.getRaw("gui.back"));

        if (buyPrice > 0) {
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#BuyButton", EventData.of("Action", "BUY"));
        } else {
            builder.set("#BuyButton.Visible", false);
        }

        if (sellPrice > 0) {
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#SellButton", EventData.of("Action", "SELL"));
        } else {
            builder.set("#SellButton.Visible", false);
        }

        EventData closeData = new EventData();
        closeData.put("Action", "CLOSE");
        closeData.put("Amount", "0");
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CancelButton", closeData);
    }

    private void bindAmountBtn(UIEventBuilder eb, String id, int change) {
        EventData data = new EventData();
        data.put("Action", "CHANGE_AMOUNT");
        data.put("Amount", String.valueOf(change));
        eb.addEventBinding(CustomUIEventBindingType.Activating, id, data);
    }

    private void refreshUI(UICommandBuilder builder, boolean sendNow) {
        builder.set("#AmountDisplay.Text", String.valueOf(amount));

        double totalBuy = buyPrice > 0 ? buyPrice * amount : 0;
        double totalSell = sellPrice > 0 ? sellPrice * amount : 0;

        if (buyPrice > 0) {
            String priceStr = String.format("%.2f", totalBuy);
            builder.set("#BuyPrice.Text", LanguageManager.getRaw("gui.trans-total-buy", "%price%", priceStr));
            builder.set("#BuyPrice.Style.TextColor", "#55FF55");
        } else {
            builder.set("#BuyPrice.Text", "");
            builder.set("#BuyPrice.Style.TextColor", "#555555");
        }

        if (sellPrice > 0) {
            String priceStr = String.format("%.2f", totalSell);
            builder.set("#SellPrice.Text", LanguageManager.getRaw("gui.trans-total-sell", "%price%", priceStr));
            builder.set("#SellPrice.Style.TextColor", "#FF5555");
        } else {
            builder.set("#SellPrice.Text", "");
            builder.set("#SellPrice.Style.TextColor", "#555555");
        }

        builder.set("#BtnMinus1.Disabled", false);
        builder.set("#BtnMinus16.Disabled", false);
        builder.set("#BtnMinus32.Disabled", false);
        builder.set("#BtnPlus1.Disabled", false);
        builder.set("#BtnPlus16.Disabled", false);
        builder.set("#BtnPlus32.Disabled", false);

        if (buyPrice > 0) builder.set("#BuyButton.Disabled", false);
        if (sellPrice > 0) builder.set("#SellButton.Disabled", false);
        builder.set("#CancelButton.Disabled", false);

        if (sendNow) {
            this.sendUpdate(builder);
        }
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull TransData data) {
        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());

        if ("CLOSE".equals(data.action)) {
            if (playerEntity != null) {
                playerEntity.getPageManager().openCustomPage(ref, store, new ShopItemsGUI(playerRef, categoryId, sourcePage));
            }
        }
        else if ("CHANGE_AMOUNT".equals(data.action)) {
            this.amount += data.amountDelta;
            if (this.amount < 1) this.amount = 1;
            if (this.amount > 100) this.amount = 100;

            refreshUI(new UICommandBuilder(), true);
        }
        else if ("BUY".equals(data.action)) {
            handleBuy(store, ref);
        }
        else if ("SELL".equals(data.action)) {
            handleSell(store, ref);
        }
    }

    private void handleBuy(Store<EntityStore> store, Ref<EntityStore> ref) {
        if (buyPrice <= 0) return;

        String uuid = playerRef.getUuid().toString();
        DataManager.UserData user = DataManager.getInstance().getUser(uuid);

        double projectedCost = buyPrice * amount;
        if (user.balance < projectedCost) {
            playerRef.sendMessage(LanguageManager.getMsg("shop.insufficient"));
            refreshUI(new UICommandBuilder(), true);
            return;
        }

        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity != null) {
            ItemStack itemToAdd = new ItemStack(material, amount);
            ItemStackTransaction transaction = playerEntity.getInventory().getCombinedHotbarFirst().addItemStack(itemToAdd);

            ItemStack remainder = transaction.getRemainder();
            int notAdded = (remainder != null && !remainder.isEmpty()) ? remainder.getQuantity() : 0;
            int actuallyAdded = amount - notAdded;

            if (actuallyAdded > 0) {
                double actualCost = buyPrice * actuallyAdded;
                user.balance -= actualCost;
                DataManager.getInstance().saveUser(uuid);

                playerEntity.getPageManager().openCustomPage(ref, store, new ShopItemsGUI(playerRef, categoryId, sourcePage));

                SoundUtil.playSoundEvent2dToPlayer(this.playerRef, SoundEvent.getAssetMap().getIndex("SFX_Armour_Bench_Craft"), SoundCategory.UI);

                playerRef.sendMessage(LanguageManager.getMsg("shop.bought", "%amount%", actuallyAdded, "%item%", formatName(material), "%price%", String.format("%.2f", actualCost)));

                if (notAdded > 0) {
                    playerRef.sendMessage(LanguageManager.getMsg("shop.full", "%amount%", notAdded));
                }
            } else {
                playerRef.sendMessage(LanguageManager.getMsg("shop.full-error"));
                refreshUI(new UICommandBuilder(), true);
            }
        }
    }

    private void handleSell(Store<EntityStore> store, Ref<EntityStore> ref) {
        if (sellPrice <= 0) return;

        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity != null) {
            int removedAmount = removeItems(playerEntity, material, amount);

            if (removedAmount > 0) {
                double profit = sellPrice * removedAmount;

                String uuid = playerRef.getUuid().toString();
                DataManager.UserData user = DataManager.getInstance().getUser(uuid);
                user.balance += profit;
                DataManager.getInstance().saveUser(uuid);

                playerEntity.getPageManager().openCustomPage(ref, store, new ShopItemsGUI(playerRef, categoryId, sourcePage));

                SoundUtil.playSoundEvent2dToPlayer(this.playerRef, SoundEvent.getAssetMap().getIndex("SFX_CREATIVE_PLAY_EYEDROPPER_SELECT"), SoundCategory.UI);

                playerRef.sendMessage(LanguageManager.getMsg("shop.sold", "%amount%", removedAmount, "%item%", formatName(material), "%price%", String.format("%.2f", profit)));

                if (removedAmount < amount) {
                    playerRef.sendMessage(LanguageManager.getMsg("shop.partial", "%amount%", removedAmount));
                }
            } else {
                playerRef.sendMessage(LanguageManager.getMsg("shop.no-item"));
                refreshUI(new UICommandBuilder(), true);
            }
        } else {
            refreshUI(new UICommandBuilder(), true);
        }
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

    public static class TransData {
        public String action;
        public int amountDelta;

        public void setAmount(String val) {
            try { this.amountDelta = Integer.parseInt(val); }
            catch (Exception e) { this.amountDelta = 0; }
        }

        public static final BuilderCodec<TransData> CODEC = BuilderCodec.builder(TransData.class, TransData::new)
                .append(new KeyedCodec<String>("Action", Codec.STRING), (TransData d, String v) -> d.action = v, (TransData d) -> d.action).add()
                .append(new KeyedCodec<String>("Amount", Codec.STRING), (TransData d, String v) -> d.setAmount(v), (TransData d) -> String.valueOf(d.amountDelta)).add()
                .build();
    }

    private int removeItems(Player player, String materialName, int amountToRemove) {
        int leftToRemove = amountToRemove;

        ItemContainer container = player.getInventory().getCombinedHotbarFirst();

        for (int i = 0; i < container.getCapacity(); i++) {
            if (leftToRemove <= 0) break;

            ItemStack stack = container.getItemStack((short) i);

            if (stack != null && !stack.isEmpty() && stack.getItem().getId().equalsIgnoreCase(materialName)) {
                int count = stack.getQuantity();
                int toTake = Math.min(leftToRemove, count);

                ItemStack newStack;
                if (toTake >= count) {
                    newStack = null;
                } else {
                    newStack = stack.withQuantity(count - toTake);
                }

                container.replaceItemStackInSlot((short) i, stack, newStack);
                leftToRemove -= toTake;
            }
        }

        return amountToRemove - leftToRemove;
    }
}