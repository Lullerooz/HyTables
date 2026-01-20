package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.gui.ShopGUI;
import dev.xqedii.xqediicore.shop.ShopManager;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

public class ShopCommand extends AbstractPlayerCommand {
    public ShopCommand() {
        super("shop", "Open server shop");
        requirePermission("xqediicore.shop");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        String[] args = context.getInputString().split("\\s+");

        if (args.length > 1 && args[1].equalsIgnoreCase("reload")) {
            String uuid = player.getUuid().toString();

            if (DataManager.getInstance().hasPermission(uuid, "xqediicore.shop.reload")) {
                ShopManager.getInstance().loadShops();
                player.sendMessage(LanguageManager.getMsg("shop.reloaded"));
            } else {
                player.sendMessage(LanguageManager.getMsg("shop.no-perm"));
            }
            return;
        }

        com.hypixel.hytale.server.core.entity.entities.Player playerEntity =
                (com.hypixel.hytale.server.core.entity.entities.Player) store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());

        if (playerEntity != null) {
            playerEntity.getPageManager().openCustomPage(ref, store, new ShopGUI(player));
        }
    }
}