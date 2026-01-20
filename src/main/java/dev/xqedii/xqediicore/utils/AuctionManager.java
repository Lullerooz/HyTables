package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;

public class AuctionManager {
    private static final AuctionManager INSTANCE = new AuctionManager();
    public static AuctionManager getInstance() { return INSTANCE; }

    public enum BuyResult { SUCCESS, NO_MONEY, ALREADY_SOLD, SELF_BUY, INVENTORY_FULL, ERROR }

    public synchronized BuyResult buyItem(PlayerRef buyerRef, Player buyerEntity, String auctionId) {
        DataManager.AuctionItem auction = DataManager.getInstance().auctions.get(auctionId);

        if (auction == null) return BuyResult.ALREADY_SOLD;
        if (auction.sellerUuid.equals(buyerRef.getUuid().toString())) return BuyResult.SELF_BUY;

        String buyerUuid = buyerRef.getUuid().toString();
        DataManager.UserData buyerData = DataManager.getInstance().getUser(buyerUuid);

        if (buyerData.balance < auction.price) return BuyResult.NO_MONEY;

        ItemStack stack = new ItemStack(auction.item.material, auction.item.amount);

        if (!canAdd(buyerEntity.getInventory().getCombinedHotbarFirst(), stack)) {
            return BuyResult.INVENTORY_FULL;
        }

        buyerData.balance -= auction.price;
        DataManager.getInstance().saveUser(buyerUuid);

        DataManager.UserData sellerData = DataManager.getInstance().getUser(auction.sellerUuid);
        sellerData.balance += auction.price;
        DataManager.getInstance().saveUser(auction.sellerUuid);

        for (PlayerRef p : Universe.get().getPlayers()) {
            if (p.getUuid().toString().equals(auction.sellerUuid)) {
                p.sendMessage(LanguageManager.getMsg("auction.sold", "%item%", formatName(auction.item.material), "%price%", auction.price));
            }
        }

        buyerEntity.getInventory().getCombinedHotbarFirst().addItemStack(stack);
        DataManager.getInstance().removeAuction(auctionId);

        return BuyResult.SUCCESS;
    }
    public boolean canAdd(ItemContainer container, ItemStack item) {
        int amountLeft = item.getQuantity();
        int maxStack = item.getItem().getMaxStack();

        for (int i = 0; i < container.getCapacity(); i++) {
            ItemStack slotItem = container.getItemStack((short)i);

            if (slotItem == null || ItemStack.isEmpty(slotItem)) {
                amountLeft -= maxStack;
            } else if (ItemStack.isStackableWith(slotItem, item)) {
                int space = maxStack - slotItem.getQuantity();
                if (space > 0) amountLeft -= space;
            }

            if (amountLeft <= 0) return true;
        }
        return false;
    }

    public String formatName(String mat) {
        String[] parts = mat.split("_");
        StringBuilder sb = new StringBuilder();
        int start = parts.length > 1 ? 1 : 0;
        for (int i = start; i < parts.length; i++) {
            String part = parts[i].toLowerCase();
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
            if (i < parts.length - 1) sb.append(" ");
        }
        return sb.toString();
    }
}