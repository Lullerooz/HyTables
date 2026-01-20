package dev.xqedii.xqediicore.holograms;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.ProjectileComponent;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.modules.entity.component.EntityScaleComponent;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class HologramEntityUtil {

    private static final double DEFAULT_LINE_SPACING = 0.3;

    public static void despawnAll() {
        for (HologramData data : HologramManager.getHolograms().values()) {
            despawnHologram(data);
        }
    }

    public static int killAllHologramEntities(World world) {
        if (world == null) return 0;

        AtomicInteger count = new AtomicInteger(0);

        world.execute(() -> {
            Store<EntityStore> store = world.getEntityStore().getStore();

            store.forEachEntityParallel((index, archetypeChunk, commandBuffer) -> {
                if (archetypeChunk.getArchetype().contains(ProjectileComponent.getComponentType()) &&
                        archetypeChunk.getArchetype().contains(Nameplate.getComponentType())) {

                    commandBuffer.removeEntity(archetypeChunk.getReferenceTo(index), RemoveReason.REMOVE);
                    count.incrementAndGet();
                }
            });
        });

        return count.get();
    }

    public static void spawnHologram(HologramData data) {
        despawnHologram(data);

        World world = Universe.get().getWorld(data.getWorldName());
        if (world == null) return;

        world.execute(() -> {
            Store<EntityStore> store = world.getEntityStore().getStore();
            EntityStore entityStore = (EntityStore) store.getExternalData();

            Vector3d basePos = data.getPosition();

            for (int i = 0; i < data.textLines.size(); i++) {
                String rawText = data.textLines.get(i);
                String finalText = ColorUtil.toLegacyString(rawText);

                double yOffset = (data.textLines.size() - 1 - i) * DEFAULT_LINE_SPACING;
                Vector3d linePos = new Vector3d(basePos.x, basePos.y + yOffset, basePos.z);

                try {
                    UUID uuid = UUID.randomUUID();

                    Holder holder = EntityStore.REGISTRY.newHolder();

                    ProjectileComponent projectile = new ProjectileComponent("Projectile");
                    holder.putComponent(ProjectileComponent.getComponentType(), (Component) projectile);

                    if (projectile.getProjectile() == null) {
                        projectile.initialize();
                    }

                    holder.putComponent(TransformComponent.getComponentType(), (Component) new TransformComponent(linePos, data.getRotation()));
                    holder.ensureComponent(Intangible.getComponentType());
                    holder.addComponent(NetworkId.getComponentType(), (Component) new NetworkId(entityStore.takeNextNetworkId()));

                    holder.addComponent(Nameplate.getComponentType(), (Component) new Nameplate(finalText));
                    holder.addComponent(UUIDComponent.getComponentType(), (Component) new UUIDComponent(uuid));

                    store.addEntity(holder, AddReason.SPAWN);
                    data.entityUuids.add(uuid);

                } catch (Exception e) {
                    System.err.println("[XqediiCore] Error spawning hologram line: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }

    public static void despawnHologram(HologramData data) {
        World world = Universe.get().getWorld(data.getWorldName());
        if (world == null) return;

        world.execute(() -> {
            Store<EntityStore> store = world.getEntityStore().getStore();
            EntityStore entityStore = (EntityStore) store.getExternalData();

            for (UUID uuid : data.entityUuids) {
                Ref ref = entityStore.getRefFromUUID(uuid);
                if (ref != null && ref.isValid()) {
                    store.removeEntity(ref, RemoveReason.REMOVE);
                }
            }
            data.entityUuids.clear();
        });
    }

    public static void refreshHologram(HologramData data) {
        despawnHologram(data);
        spawnHologram(data);
    }
}