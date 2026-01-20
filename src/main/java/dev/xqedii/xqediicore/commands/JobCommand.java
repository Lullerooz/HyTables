package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.gui.JobGUI;

public class JobCommand extends AbstractPlayerCommand {
    public JobCommand(String name) {
        super(name, "Open job selection menu");
        requirePermission("xqediicore.job");
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity != null) {
            playerEntity.getPageManager().openCustomPage(ref, store, new JobGUI(playerRef));
        }
    }
}