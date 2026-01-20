package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.gui.RtpGUI;

public class RtpCommand extends AbstractPlayerCommand {

    public RtpCommand(String name) {
        super(name, "Random Teleport");
        requirePermission("xqediicore.rtp.default");
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
        Player playerComp = store.getComponent(ref, Player.getComponentType());

        if (playerComp != null) {
            RtpGUI gui = new RtpGUI(playerRef);
            playerComp.getPageManager().openCustomPage(ref, store, gui);
        }
    }
}