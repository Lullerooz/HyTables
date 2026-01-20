package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class TeleportUtil {

    public static void teleport(Store<EntityStore> store, Ref<EntityStore> ref, String worldName, double x, double y, double z, float yaw, float pitch) {
        if (store == null || ref == null || !ref.isValid()) return;

        final String finalWorldName = (worldName == null) ? "default" : worldName;

        // 1. Obsługa wątków
        if (!store.isInThread()) {
            try {
                EntityStore es = store.getExternalData();
                if (es != null && es.getWorld() != null) {
                    World sourceWorld = es.getWorld();
                    sourceWorld.execute(() -> teleport(store, ref, finalWorldName, x, y, z, yaw, pitch));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return;
        }

        World targetWorld = Universe.get().getWorld(finalWorldName);
        if (targetWorld == null) targetWorld = Universe.get().getDefaultWorld();
        if (targetWorld == null) return;

        World sourceWorld = store.getExternalData().getWorld();
        boolean isCrossWorld = sourceWorld != null && !sourceWorld.equals(targetWorld);

        // Fix: Store nie ma metody hasComponent, sprawdzamy getComponent != null
        boolean isPlayer = store.getComponent(ref, Player.getComponentType()) != null;

        // Logika teleportacji
        try {
            Vector3d pos = new Vector3d(x, y, z);
            Vector3f rot = new Vector3f(pitch, yaw, 0.0f);
            ComponentType<EntityStore, Teleport> type = Teleport.getComponentType();

            // Zawsze używamy komponentu Teleport jako podstawy, bo jest bezpieczny dla serwera.
            // Dla graczy cross-world lepiej używać teleportToSpawn (poniżej),
            // ale ta metoda musi działać jako fallback dla czystego ECS.
            store.removeComponentIfExists(ref, type);
            store.putComponent(ref, type, new Teleport(targetWorld, pos, rot));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void teleportToSpawn(PlayerRef playerRef, DataManager.SavedLocation spawn) {
        if (playerRef == null || !playerRef.isValid()) return;

        // Fix: PlayerRef nie ma metody get(). Musimy pobrać referencję ECS.
        Ref<EntityStore> ref = playerRef.getReference();
        if (ref == null || !ref.isValid()) return;
        Store<EntityStore> store = ref.getStore();

        // Pobieramy świat źródłowy z ECS
        World sourceWorld = null;
        try {
            EntityStore es = store.getExternalData();
            if (es != null) {
                sourceWorld = es.getWorld();
            }
        } catch (Exception ignored) {}

        // Wątki
        if (sourceWorld != null && !sourceWorld.isInThread()) {
            sourceWorld.execute(() -> teleportToSpawn(playerRef, spawn));
            return;
        }

        final String targetWorldName = (spawn.world == null) ? "default" : spawn.world;
        World targetWorld = Universe.get().getWorld(targetWorldName);
        if (targetWorld == null) targetWorld = Universe.get().getDefaultWorld();
        if (targetWorld == null) return;

        // Teleportacja
        if (sourceWorld != null && !sourceWorld.equals(targetWorld)) {
            // CROSS-WORLD: Używamy addPlayer dla bezpieczeństwa klienta
            try {
                playerRef.removeFromStore();

                Vector3d pos = new Vector3d(spawn.x, spawn.y, spawn.z);
                Vector3f rot = new Vector3f((float)spawn.pitch, (float)spawn.yaw, 0.0f);
                Transform transform = new Transform(pos, rot);

                targetWorld.addPlayer(playerRef, transform);
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            // SAME-WORLD: Komponent ECS jest szybszy i bezpieczny
            teleport(store, ref, targetWorldName, spawn.x, spawn.y, spawn.z, (float)spawn.yaw, (float)spawn.pitch);
        }
    }

    public static void teleport(Store<EntityStore> store, Ref<EntityStore> ref, String overrideWorldName, DataManager.SavedLocation loc) {
        if (loc == null) return;
        String targetWorldName = (overrideWorldName != null) ? overrideWorldName : loc.world;
        teleport(store, ref, targetWorldName, loc.x, loc.y, loc.z, (float) loc.yaw, (float) loc.pitch);
    }

    public static void teleportToSpawnBuffered(Ref<EntityStore> ref, CommandBuffer<EntityStore> buffer, DataManager.SavedLocation spawn) {
        String worldName = (spawn.world != null) ? spawn.world : "default";
        World targetWorld = Universe.get().getWorld(worldName);
        if (targetWorld == null) targetWorld = Universe.get().getDefaultWorld();
        if (targetWorld == null) return;

        Vector3d position = new Vector3d(spawn.x, spawn.y, spawn.z);
        Vector3f rotation = new Vector3f((float) spawn.pitch, (float) spawn.yaw, 0.0f);

        Teleport teleport = new Teleport(targetWorld, position, rotation);
        buffer.addComponent(ref, Teleport.getComponentType(), teleport);
    }

    public static DataManager.SavedLocation findSafeLocation(String worldName, int range) {
        World world = Universe.get().getWorld(worldName);
        if (world == null) return null;

        int attempts = 15;
        for (int i = 0; i < attempts; i++) {
            double rawX = (Math.random() * range * 2) - range;
            double rawZ = (Math.random() * range * 2) - range;
            int blockX = (int) Math.floor(rawX);
            int blockZ = (int) Math.floor(rawZ);
            long chunkIndex = ChunkUtil.indexChunkFromBlock(blockX, blockZ);

            try {
                CompletableFuture<WorldChunk> future = world.getChunkAsync(chunkIndex);
                WorldChunk chunk = future.join();

                if (chunk != null) {
                    for (int y = 250; y > 0; y--) {
                        int localX = blockX & 31;
                        int localZ = blockZ & 31;
                        int blockId = getBlockIdSafe(chunk, localX, y, localZ);

                        if (blockId != 0) {
                            int b1 = getBlockIdSafe(chunk, localX, y + 1, localZ);
                            int b2 = getBlockIdSafe(chunk, localX, y + 2, localZ);
                            if (b1 == 0 && b2 == 0) {
                                return new DataManager.SavedLocation(worldName, blockX + 0.5, y + 1, blockZ + 0.5, 0, 0);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static int getBlockIdSafe(WorldChunk chunk, int x, int y, int z) {
        try { return chunk.getBlock(x, y, z); } catch (Throwable e) { return 0; }
    }

    public static void playRtpEffect(PlayerRef player, String targetWorldName, DataManager.SavedLocation loc) {
        String safeTargetWorldName = (targetWorldName == null) ? "default" : targetWorldName;
        String currentWorldName = "<unknown>";

        if (player != null && player.isValid()) {
            try {
                EntityStore es = player.getReference().getStore().getExternalData();
                if (es != null && es.getWorld() != null) {
                    currentWorldName = es.getWorld().getName();
                }
            } catch (Exception ignored) {}
        }

        long delay = currentWorldName.equals(safeTargetWorldName) ? 0 : 750;

        com.hypixel.hytale.server.core.HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
            World targetWorld = Universe.get().getWorld(safeTargetWorldName);
            if (targetWorld == null) return;

            targetWorld.execute(() -> {
                try {
                    Vector3d pos = new Vector3d(loc.x, loc.y + 1.0, loc.z);
                    Vector3f zeroRot = new Vector3f(0, 0, 0);

                    ObjectArrayList<Ref<EntityStore>> receivers = new ObjectArrayList<>();
                    for (PlayerRef p : targetWorld.getPlayerRefs()) {
                        if (p.isValid() && p.getReference() != null) {
                            receivers.add(p.getReference());
                        }
                    }

                    if (receivers.isEmpty()) return;
                    Store<EntityStore> store = receivers.get(0).getStore();

                    ParticleUtil.spawnParticleEffect(
                            "MemoryUnlock",
                            pos,
                            zeroRot,
                            receivers,
                            store
                    );
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }, delay, TimeUnit.MILLISECONDS);
    }
}