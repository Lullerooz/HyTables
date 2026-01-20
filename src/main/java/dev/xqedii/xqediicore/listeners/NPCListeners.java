package dev.xqedii.xqediicore.listeners;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerInteractEvent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.NPCManager;

import java.util.function.Consumer;

public class NPCListeners implements Consumer<PlayerInteractEvent> {

    @Override
    public void accept(PlayerInteractEvent event) {
        if (event.isCancelled()) return;

        Ref<EntityStore> targetRef = event.getTargetRef();

        if (targetRef == null || !targetRef.isValid()) return;

        Player playerEntity = event.getPlayer();
        if (playerEntity == null) return;

        Store<EntityStore> store = targetRef.getStore();
        if (store == null) return;

        UUIDComponent uuidComp = store.getComponent(targetRef, UUIDComponent.getComponentType());
        if (uuidComp == null) return;

        String npcName = NPCManager.getInstance().getNpcNameFromEntity(uuidComp.getUuid());
        if (npcName == null) return;

        DataManager.NPCData data = DataManager.getInstance().getNPC(npcName);
        if (data != null && data.command != null && !data.command.isEmpty()) {
            String cmd = data.command.startsWith("/") ? data.command.substring(1) : data.command;

            CommandManager.get().handleCommand(playerEntity, cmd);
        }
    }
}