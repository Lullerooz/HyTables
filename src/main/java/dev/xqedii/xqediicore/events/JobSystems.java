package dev.xqedii.xqediicore.events;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentRegistryProxy;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.system.ISystem;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.event.events.ecs.PlaceBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.JobManager;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class JobSystems {

    private static final Map<UUID, Long> lastPlaceTime = new ConcurrentHashMap<>();

    public void register(ComponentRegistryProxy<EntityStore> registry) {
        registry.registerSystem((ISystem) new MinerJobSystem());
        registry.registerSystem((ISystem) new BuilderJobSystem());
    }

    private static class MinerJobSystem extends EntityEventSystem<EntityStore, BreakBlockEvent> {
        public MinerJobSystem() { super(BreakBlockEvent.class); }

        @Override
        public Query<EntityStore> getQuery() { return Query.any(); }

        @Override
        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, BreakBlockEvent event) {
            if (event.isCancelled()) return;

            PlayerRef player = (PlayerRef) chunk.getComponent(index, PlayerRef.getComponentType());

            if (player != null) {
                long lastPlace = lastPlaceTime.getOrDefault(player.getUuid(), 0L);
                if (System.currentTimeMillis() - lastPlace < 500) {
                    return;
                }

                JobManager.getInstance().handleAction(player, "Miner");
            }
        }
    }

    private static class BuilderJobSystem extends EntityEventSystem<EntityStore, PlaceBlockEvent> {
        public BuilderJobSystem() { super(PlaceBlockEvent.class); }

        @Override
        public Query<EntityStore> getQuery() { return Query.any(); }

        @Override
        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, PlaceBlockEvent event) {
            if (event.isCancelled()) return;

            PlayerRef player = (PlayerRef) chunk.getComponent(index, PlayerRef.getComponentType());

            if (player != null) {
                lastPlaceTime.put(player.getUuid(), System.currentTimeMillis());

                JobManager.getInstance().handleAction(player, "Builder");
            }
        }
    }
}