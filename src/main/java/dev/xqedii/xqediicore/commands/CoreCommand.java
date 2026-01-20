package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.LanguageManager;

import java.awt.*;

public class CoreCommand extends AbstractPlayerCommand {

    public CoreCommand(String name) {
        super(name, "Shows plugin info");
        requirePermission("xqediicore.info");
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
        playerRef.sendMessage(ColorUtil.colorize(""));
        playerRef.sendMessage(LanguageManager.getMsg("info.core-header"));
        playerRef.sendMessage(LanguageManager.getMsg("info.core-sub"));
        playerRef.sendMessage(ColorUtil.colorize(""));
    }
}