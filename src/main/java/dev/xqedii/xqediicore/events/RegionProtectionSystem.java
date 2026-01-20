package dev.xqedii.xqediicore.events;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentRegistryProxy;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.system.ISystem;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.event.events.ecs.PlaceBlockEvent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.component.system.RefChangeSystem;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.RootDependency;
import java.util.Collections;
import java.util.Set;

import javax.annotation.Nonnull;
import java.util.UUID;

public class RegionProtectionSystem {

    private static final String BYPASS_PERMISSION = "xqediicore.region.bypass";

    public void register(@Nonnull ComponentRegistryProxy<EntityStore> registry) {
        registry.registerSystem((ISystem) new BreakBlockProtectionSystem());
        registry.registerSystem((ISystem) new PlaceBlockProtectionSystem());
        registry.registerSystem((ISystem) new UseBlockProtectionSystem());
        registry.registerSystem((ISystem) new PvPProtectionSystem());
    }

    private static boolean canBypass(UUID playerUuid) {
        boolean hasPerm = PermissionsModule.get().hasPermission(playerUuid, BYPASS_PERMISSION);
        if (hasPerm) {
        }
        return hasPerm;
    }

    private static void sendDenyMessage(PlayerRef player, DataManager.Region region) {
        if (player != null) {
            String msg = region.flags.getOrDefault("deny-message", "&cYou can't do this here!");
            player.sendMessage(ColorUtil.colorize(msg));
        }
    }

    private static boolean isDenied(String flagValue) {
        return flagValue.equalsIgnoreCase("false") || flagValue.equalsIgnoreCase("deny");
    }

    private static class BreakBlockProtectionSystem extends EntityEventSystem<EntityStore, BreakBlockEvent> {
        BreakBlockProtectionSystem() { super(BreakBlockEvent.class); }

        public Query<EntityStore> getQuery() { return Query.any(); }

        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, BreakBlockEvent event) {
            if (event.isCancelled()) return;

            PlayerRef player = (PlayerRef) chunk.getComponent(index, PlayerRef.getComponentType());

            Vector3i pos = event.getTargetBlock();
            String worldName = store.getExternalData().getWorld().getName();
            DataManager.Region region = DataManager.getInstance().getRegionAt(worldName, pos.x, pos.y, pos.z);

            if (region != null) {

                String flag = region.flags.getOrDefault("block-break", "true");

                if (isDenied(flag)) {
                    if (player != null) {
                        if (canBypass(player.getUuid())) return;
                    }

                    event.setCancelled(true);
                    if (player != null) sendDenyMessage(player, region);
                }
            }
        }
    }

    private static class PlaceBlockProtectionSystem extends EntityEventSystem<EntityStore, PlaceBlockEvent> {
        PlaceBlockProtectionSystem() { super(PlaceBlockEvent.class); }

        public Query<EntityStore> getQuery() { return Query.any(); }

        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, PlaceBlockEvent event) {
            if (event.isCancelled()) return;

            PlayerRef player = (PlayerRef) chunk.getComponent(index, PlayerRef.getComponentType());

            Vector3i pos = event.getTargetBlock();
            String worldName = store.getExternalData().getWorld().getName();
            DataManager.Region region = DataManager.getInstance().getRegionAt(worldName, pos.x, pos.y, pos.z);

            if (region != null) {

                String flag = region.flags.getOrDefault("block-place", "true");

                if (isDenied(flag)) {
                    if (player != null) {
                        if (canBypass(player.getUuid())) return;
                    }

                    event.setCancelled(true);
                    if (player != null) sendDenyMessage(player, region);
                }
            }
        }
    }

    private static class UseBlockProtectionSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {
        UseBlockProtectionSystem() { super(UseBlockEvent.Pre.class); }

        public Query<EntityStore> getQuery() { return Query.any(); }

        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, UseBlockEvent.Pre event) {
            if (event.isCancelled()) return;

            PlayerRef player = (PlayerRef) chunk.getComponent(index, PlayerRef.getComponentType());
            Vector3i pos = event.getTargetBlock();
            String worldName = store.getExternalData().getWorld().getName();

            if (DataManager.getInstance().getCrateAt(worldName, pos.x, pos.y, pos.z) != null) {
                return;
            }
            DataManager.Region region = DataManager.getInstance().getRegionAt(worldName, pos.x, pos.y, pos.z);

            if (region != null) {
                String flag = region.flags.getOrDefault("interaction", "false");

                if (isDenied(flag)) {
                    if (player != null && canBypass(player.getUuid())) return;

                    event.setCancelled(true);
                    if (player != null) sendDenyMessage(player, region);
                }
            }
        }
    }
    private static class PvPProtectionSystem extends EntityEventSystem<EntityStore, Damage> {
        PvPProtectionSystem() { super(Damage.class); }

        public Query<EntityStore> getQuery() { return Query.any(); }

        @Override
        public Set<Dependency<EntityStore>> getDependencies() {
            return Collections.singleton(RootDependency.first());
        }

        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer, Damage event) {
            if (event.isCancelled()) return;

            TransformComponent transform = (TransformComponent) chunk.getComponent(index, TransformComponent.getComponentType());
            if (transform == null) return;

            Vector3d pos = transform.getPosition();
            String worldName = store.getExternalData().getWorld().getName();
            DataManager.Region region = DataManager.getInstance().getRegionAt(worldName, pos.x, pos.y, pos.z);

            if (region != null) {
                String flag = region.flags.getOrDefault("pvp", "true");

                if (isDenied(flag)) {
                    event.setCancelled(true);
                }
            }
        }
    }
}