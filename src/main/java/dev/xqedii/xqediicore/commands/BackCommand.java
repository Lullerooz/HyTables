package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;

public class BackCommand extends AbstractPlayerCommand {

    public BackCommand() {
        super("back", "Teleport to last death location");
        requirePermission("xqediicore.back");
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        String uuid = player.getUuid().toString();
        DataManager.UserData user = DataManager.getInstance().getUser(uuid);

        if (user.lastDeathLocation == null) {
            player.sendMessage(LanguageManager.getMsg("death.back-none"));
            return;
        }

        DataManager.SavedLocation loc = user.lastDeathLocation;

        TeleportUtil.teleport(store, ref, loc.world, loc);
        player.sendMessage(LanguageManager.getMsg("death.back-tp"));

        user.lastDeathLocation = null;

        DataManager.getInstance().saveUser(uuid);
    }
}