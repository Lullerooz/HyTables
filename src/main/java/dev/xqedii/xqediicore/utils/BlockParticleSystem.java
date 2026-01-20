package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class BlockParticleSystem implements Runnable {

    public void start() {
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(this, 0, 100, TimeUnit.MILLISECONDS);
    }

    @Override
    public void run() {
        try {
            long now = System.currentTimeMillis();

            for (DataManager.BlockParticle bp : DataManager.getInstance().getBlockParticles()) {
                if (bp.interval > 0 && now - bp.lastSpawnTime >= (bp.interval * 1000)) {
                    spawn(bp);
                    bp.lastSpawnTime = now;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void spawn(DataManager.BlockParticle bp) {
        String worldName = bp.location.world;
        if (worldName == null) worldName = "default";

        World world = Universe.get().getWorld(worldName);

        if (world != null) {
            world.execute(() -> {
                Vector3d pos = new Vector3d(bp.location.x, bp.location.y, bp.location.z);

                List<Ref<EntityStore>> receivers = new ArrayList<>();
                Store<EntityStore> validStore = null;

                for (PlayerRef p : world.getPlayerRefs()) {
                    if (p.getReference() != null && p.getReference().isValid()) {
                        receivers.add(p.getReference());
                        if (validStore == null) {
                            validStore = p.getReference().getStore();
                        }
                    }
                }

                if (!receivers.isEmpty() && validStore != null) {
                    try {
                        ParticleUtil.spawnParticleEffect(
                                bp.particleName,
                                pos,
                                new Vector3f(0, 0, 0),
                                receivers,
                                validStore
                        );
                    } catch (Exception e) {
                        System.err.println("[XqediiCore] Failed to spawn particle: " + bp.particleName);
                    }
                }
            });
        }
    }
}