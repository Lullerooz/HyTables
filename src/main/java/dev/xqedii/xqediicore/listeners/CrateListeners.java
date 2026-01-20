package dev.xqedii.xqediicore.listeners;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.system.ISystem;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.gui.CratePreviewGUI;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.CrateManager;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;
import java.util.UUID;

public class CrateListeners {

    public void register(com.hypixel.hytale.component.ComponentRegistryProxy<EntityStore> registry) {
        registry.registerSystem((ISystem) new BreakBlockSystem());
        registry.registerSystem((ISystem) new InteractBlockSystem());
    }

    private static class BreakBlockSystem extends EntityEventSystem<EntityStore, BreakBlockEvent> {
        BreakBlockSystem() { super(BreakBlockEvent.class); }

        public Query<EntityStore> getQuery() { return Query.any(); }

        @SuppressWarnings("deprecation")
        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, BreakBlockEvent event) {
            if (event.isCancelled()) return;

            PlayerRef playerRef = (PlayerRef) chunk.getComponent(index, PlayerRef.getComponentType());
            com.hypixel.hytale.server.core.entity.entities.Player playerEntity =
                    (com.hypixel.hytale.server.core.entity.entities.Player) chunk.getComponent(index, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());

            if (playerRef == null || playerEntity == null) return;

            UUID uuid = playerRef.getUuid();
            Vector3i pos = event.getTargetBlock();
            String worldName = store.getExternalData().getWorld().getName();

            if (CrateManager.getInstance().settingLocation.containsKey(uuid)) {
                event.setCancelled(true);
                String crateId = CrateManager.getInstance().settingLocation.remove(uuid);
                DataManager.Crate crate = DataManager.getInstance().getCrate(crateId);
                if (crate != null) {
                    crate.location = new DataManager.SavedLocation(worldName, pos.x, pos.y, pos.z, 0, 0);
                    DataManager.getInstance().saveCrate(crate);
                    playerRef.sendMessage(LanguageManager.getMsg("crates.loc-set", "%crate%", crate.displayName));
                }
                return;
            }

            DataManager.Crate crate = DataManager.getInstance().getCrateAt(worldName, pos.x, pos.y, pos.z);
            if (crate != null) {
                event.setCancelled(true);

                playerEntity.getPageManager().openCustomPage(
                        playerEntity.getReference(),
                        store,
                        new CratePreviewGUI(playerRef, crate.id)
                );
            }
        }
    }

    private static class InteractBlockSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {
        InteractBlockSystem() { super(UseBlockEvent.Pre.class); }

        public Query<EntityStore> getQuery() { return Query.any(); }

        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, UseBlockEvent.Pre event) {
            if (event.isCancelled()) return;

            PlayerRef playerRef = (PlayerRef) chunk.getComponent(index, PlayerRef.getComponentType());
            com.hypixel.hytale.server.core.entity.entities.Player playerEntity =
                    (com.hypixel.hytale.server.core.entity.entities.Player) chunk.getComponent(index, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());

            if (playerRef == null || playerEntity == null) return;

            Vector3i pos = event.getTargetBlock();
            String worldName = store.getExternalData().getWorld().getName();

            DataManager.Crate crate = DataManager.getInstance().getCrateAt(worldName, pos.x, pos.y, pos.z);

            if (crate != null) {
                event.setCancelled(true);

                playerEntity.getPageManager().openCustomPage(
                        playerEntity.getReference(),
                        store,
                        new CratePreviewGUI(playerRef, crate.id)
                );
            }
        }
    }
}