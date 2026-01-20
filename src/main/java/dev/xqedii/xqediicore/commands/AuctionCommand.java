package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.gui.AuctionHouseGUI;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import java.util.UUID;

public class AuctionCommand extends AbstractPlayerCommand {

    public AuctionCommand(String name) {
        super(name, "Auction House");
        requirePermission("xqediicore.auctions");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        String[] args = context.getInputString().split("\\s+");
        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity == null) return;

        if (args.length >= 2 && args[1].equalsIgnoreCase("sell")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("auction.usage", "%usage%", "/" + this.getName() + " sell <price>"));
                return;
            }

            double price;
            try {
                price = Double.parseDouble(args[2]);
            } catch (NumberFormatException e) {
                player.sendMessage(LanguageManager.getMsg("auction.invalid-price"));
                return;
            }

            if (price <= 0) {
                player.sendMessage(LanguageManager.getMsg("auction.invalid-price"));
                return;
            }

            byte slotIndex = playerEntity.getInventory().getActiveHotbarSlot();
            ItemStack inHand = playerEntity.getInventory().getHotbar().getItemStack((short) slotIndex);

            if (inHand == null || inHand.isEmpty()) {
                player.sendMessage(LanguageManager.getMsg("auction.no-item-hand"));
                return;
            }
            String uuid = player.getUuid().toString();
            long currentAuctions = DataManager.getInstance().auctions.values().stream()
                    .filter(a -> a.sellerUuid.equals(uuid))
                    .count();

            int limit = getAuctionLimit(uuid);

            if (currentAuctions >= limit) {
                player.sendMessage(LanguageManager.getMsg("auction.limit-reached", "%limit%", limit));
                return;
            }

            String id = UUID.randomUUID().toString();
            DataManager.SavedItem savedItem = new DataManager.SavedItem(inHand.getItemId(), inHand.getQuantity());

            DataManager.AuctionItem auction = new DataManager.AuctionItem(
                    id,
                    player.getUuid().toString(),
                    player.getUsername(),
                    price,
                    System.currentTimeMillis(),
                    savedItem
            );

            DataManager.getInstance().addAuction(auction);

            playerEntity.getInventory().getHotbar().replaceItemStackInSlot((short) slotIndex, inHand, null);

            player.sendMessage(LanguageManager.getMsg("auction.listed", "%price%", price));
            return;
        }

        playerEntity.getPageManager().openCustomPage(ref, store, new AuctionHouseGUI(player, 1, false));
    }
    private int getAuctionLimit(String uuid) {
        if (DataManager.getInstance().hasPermission(uuid, "xqediicore.auctions.limit.*")) return 100;

        for (int i = 50; i >= 1; i--) {
            if (DataManager.getInstance().hasPermission(uuid, "xqediicore.auctions.limit." + i)) {
                return i;
            }
        }
        return 3;
    }
}