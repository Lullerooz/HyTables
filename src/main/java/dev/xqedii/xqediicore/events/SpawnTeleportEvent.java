package dev.xqedii.xqediicore.events;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentRegistryProxy;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.ISystem;
import com.hypixel.hytale.component.system.RefChangeSystem;
import com.hypixel.hytale.event.EventRegistry;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.Universe;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SpawnTeleportEvent {

    private final DataManager dataManager;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final Set<UUID> joinedPlayers = Collections.synchronizedSet(new HashSet<>());

    public SpawnTeleportEvent(@Nonnull DataManager dataManager) {
        this.dataManager = dataManager;
    }

    public void registerEvents(@Nonnull EventRegistry eventRegistry) {
        eventRegistry.registerGlobal(PlayerReadyEvent.class, event -> {
            Ref<EntityStore> ref = event.getPlayerRef();
            if (!ref.isValid()) return;

            Store<EntityStore> store = ref.getStore();
            EntityStore entityStore = store.getExternalData();
            World world = entityStore.getWorld();

            if (world != null) {
                world.execute(() -> {
                    if (!ref.isValid()) return;

                    PlayerRef playerRef = (PlayerRef) store.getComponent(ref, PlayerRef.getComponentType());
                    if (playerRef == null) return;

                    UUID uuid = playerRef.getUuid();

                    if (joinedPlayers.contains(uuid)) {
                        return;
                    }
                    joinedPlayers.add(uuid);

                    String uuidStr = uuid.toString();

                    boolean playedBefore = this.dataManager.hasPlayedBefore(uuidStr);

                    DataManager.getInstance().getUser(uuidStr);

                    boolean onJoin = this.dataManager.getConfigBoolean("spawn.teleport-on-join");
                    boolean onFirstJoin = this.dataManager.getConfigBoolean("spawn.teleport-on-first-join");

                    if (onJoin || (onFirstJoin && !playedBefore)) {
                        DataManager.SavedLocation spawn = this.dataManager.getSpawn();
                        if (spawn != null) {
                            String spawnWorldName = (spawn.world != null) ? spawn.world : "default";
                            boolean sameWorld = world.getName().equals(spawnWorldName);

                            if (!sameWorld) {
                                scheduler.schedule(() -> {
                                    try {
                                        if (world.isAlive()) {
                                            world.execute(() -> {
                                                if (playerRef.isValid()) {
                                                    TeleportUtil.teleportToSpawn(playerRef, spawn);
                                                    playSpawnParticle(store, ref);
                                                    SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_STAFF_FLAME_CONSUME_CHARGE_1"), SoundCategory.UI);
                                                    sendMotd(playerRef);
                                                }
                                            });
                                        }
                                    } catch (Exception e) { e.printStackTrace(); }
                                }, 1000, TimeUnit.MILLISECONDS);
                            } else {
                                playSpawnParticle(store, ref);
                                SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_STAFF_FLAME_CONSUME_CHARGE_1"), SoundCategory.UI);
                                sendMotd(playerRef);
                            }
                        }
                    } else {
                        sendMotd(playerRef);
                    }

                    DataManager.getInstance().saveUser(uuidStr);
                });
            }
        });

        eventRegistry.registerGlobal(PlayerDisconnectEvent.class, event -> {
            joinedPlayers.remove(event.getPlayerRef().getUuid());
        });
    }

    public void registerSystems(@Nonnull ComponentRegistryProxy<EntityStore> registry) {
        registry.registerSystem((ISystem) new RespawnTeleportSystem(this.dataManager));
    }

    private void sendMotd(PlayerRef player) {
        List<String> motdLines = dev.xqedii.xqediicore.utils.LanguageManager.getInstance().getStringList("motd");

        if (motdLines != null && !motdLines.isEmpty()) {
            String username = player.getUsername();
            int onlineCount = com.hypixel.hytale.server.core.universe.Universe.get().getPlayers().size();
            String onlineStr = String.valueOf(onlineCount);

            for (String line : motdLines) {
                String formatted = line.replace("%player%", username)
                        .replace("%online%", onlineStr);
                player.sendMessage(ColorUtil.colorize(formatted));
            }
        }
    }

    public static void playSpawnParticle(Store<EntityStore> store, Ref<EntityStore> ref) {
        DataManager.BlockParticle spawnParticle = DataManager.getInstance().getBlockParticle("spawn");

        if (spawnParticle != null) {
            try {
                Vector3d pos = new Vector3d(
                        spawnParticle.location.x,
                        spawnParticle.location.y,
                        spawnParticle.location.z
                );

                ParticleUtil.spawnParticleEffect(
                        spawnParticle.particleName,
                        pos,
                        new Vector3f(0, 0, 0),
                        Collections.singletonList(ref),
                        store
                );
            } catch (Exception ignored) {}
        }
    }

    private static class RespawnTeleportSystem extends RefChangeSystem<EntityStore, DeathComponent> {
        private final DataManager dataManager;

        RespawnTeleportSystem(DataManager dataManager) {
            this.dataManager = dataManager;
        }

        @Nonnull
        @Override
        public ComponentType<EntityStore, DeathComponent> componentType() {
            return DeathComponent.getComponentType();
        }

        @Override
        public Query<EntityStore> getQuery() { return Query.any(); }

        @Override
        public void onComponentAdded(@Nonnull Ref<EntityStore> ref, @Nonnull DeathComponent component, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer) {}

        @Override
        public void onComponentSet(@Nonnull Ref<EntityStore> ref, DeathComponent oldComponent, @Nonnull DeathComponent newComponent, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer) {}

        @Override
        public void onComponentRemoved(@Nonnull Ref<EntityStore> ref, @Nonnull DeathComponent component, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer) {
            boolean onRespawn = this.dataManager.getConfigBoolean("spawn.teleport-on-respawn");

            if (onRespawn) {
                EntityStore entityStore = store.getExternalData();
                World currentWorld = entityStore.getWorld();
                if (currentWorld == null) return;

                PlayerRef oldPlayerComp = (PlayerRef) store.getComponent(ref, PlayerRef.getComponentType());
                if (oldPlayerComp == null) return;
                UUID playerUUID = oldPlayerComp.getUuid();

                DataManager.SavedLocation spawn = this.dataManager.getSpawn();
                if (spawn == null) return;

                String targetWorldName = (spawn.world != null) ? spawn.world : "default";
                String currentWorldName = currentWorld.getName();
                boolean changingWorld = !currentWorldName.equals(targetWorldName);

                HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
                    currentWorld.execute(() -> {
                        if (ref.isValid()) {
                            TeleportUtil.teleportToSpawn(oldPlayerComp, spawn);
                        }
                    });
                }, 50L, TimeUnit.MILLISECONDS);

                long effectDelay = changingWorld ? 500L : 150L;

                HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
                    World targetWorld = Universe.get().getWorld(targetWorldName);
                    if (targetWorld != null) {
                        targetWorld.execute(() -> {
                            EntityStore newStore = targetWorld.getEntityStore();
                            Ref<EntityStore> newRef = newStore.getRefFromUUID(playerUUID);

                            if (newRef != null && newRef.isValid()) {
                                SpawnTeleportEvent.playSpawnParticle(newRef.getStore(), newRef);

                                PlayerRef newPlayerComp = (PlayerRef) newRef.getStore().getComponent(newRef, PlayerRef.getComponentType());
                                if (newPlayerComp != null) {
                                    SoundUtil.playSoundEvent2dToPlayer(newPlayerComp, SoundEvent.getAssetMap().getIndex("SFX_STAFF_FLAME_CONSUME_CHARGE_1"), SoundCategory.UI);
                                }
                            }
                        });
                    }
                }, effectDelay, TimeUnit.MILLISECONDS);
            }
        }
    }
}