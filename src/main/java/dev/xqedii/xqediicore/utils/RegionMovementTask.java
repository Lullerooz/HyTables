package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;

import java.util.concurrent.TimeUnit;

public class RegionMovementTask implements Runnable {

    public void start() {
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(this, 1000, 200, TimeUnit.MILLISECONDS);
    }

    @Override
    public void run() {
        try {
            Universe universe = Universe.get();
            if (universe == null) {
                return;
            }

            for (World world : universe.getWorlds().values()) {
                world.execute(() -> {
                    for (PlayerRef player : world.getPlayerRefs()) {
                        processPlayer(world, player);
                    }
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void processPlayer(World world, PlayerRef playerRef) {
        if (playerRef == null) return;

        Ref<EntityStore> ref = world.getEntityStore().getRefFromUUID(playerRef.getUuid());

        if (ref == null || !ref.isValid()) return;

        Store<EntityStore> store = world.getEntityStore().getStore();
        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());

        if (transform == null) return;

        DataManager.UserData user = DataManager.getInstance().getUser(playerRef.getUuid().toString());
        if (user == null) {
            return;
        }

        Vector3d pos = transform.getPosition();
        String worldName = world.getName();

        DataManager.Region currentRegion = DataManager.getInstance().getRegionAt(worldName, pos.x, pos.y, pos.z);

        String currentRegionName = (currentRegion != null) ? currentRegion.name : null;
        String lastRegionName = user.lastRegionName;

        if (currentRegionName != null && !currentRegionName.equals(lastRegionName)) {
            String command = currentRegion.flags.get("entry-command");
            if (command != null && !command.isEmpty()) {
                executeEntryCommand(playerRef, command);
            }
        }

        user.lastRegionName = currentRegionName;
    }

    private void executeEntryCommand(PlayerRef playerRef, String command) {
        String finalCommand = command.replace("%player%", playerRef.getUsername());

        try {
            Ref<EntityStore> entityRef = playerRef.getReference();
            if (entityRef != null && entityRef.isValid()) {
                Store<EntityStore> store = entityRef.getStore();
                if (store != null) {
                    Player playerEntity = store.getComponent(entityRef, Player.getComponentType());

                    if (playerEntity != null) {
                        HytaleServer.get().getCommandManager().handleCommand(playerEntity, finalCommand);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}