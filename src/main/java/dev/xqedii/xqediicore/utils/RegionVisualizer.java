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
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.concurrent.TimeUnit;

public class RegionVisualizer implements Runnable {

    private static final String PARTICLE_NAME = "Potion_Signature_Burst";

    public void start() {
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(this, 0, 300, TimeUnit.MILLISECONDS);
    }

    @Override
    public void run() {
        try {
            Universe universe = Universe.get();
            if (universe == null) return;
            for (World world : universe.getWorlds().values()) {

                world.execute(() -> processWorld(world));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void processWorld(World world) {
        for (PlayerRef player : world.getPlayerRefs()) {
            if (player.getReference() == null || !player.getReference().isValid()) continue;

            DataManager.UserData user = DataManager.getInstance().getUser(player.getUuid().toString());

            if (user != null && user.pos1 != null && user.pos2 != null) {
                drawOutline(player, user.pos1, user.pos2);
            }
        }
    }

    private void drawOutline(PlayerRef player, DataManager.SavedLocation p1, DataManager.SavedLocation p2) {
        double minX = Math.min(p1.x, p2.x);
        double minY = Math.min(p1.y, p2.y);
        double minZ = Math.min(p1.z, p2.z);
        double maxX = Math.max(p1.x, p2.x) + 1.0;
        double maxY = Math.max(p1.y, p2.y) + 1.0;
        double maxZ = Math.max(p1.z, p2.z) + 1.0;

        spawnLine(player, minX, minY, minZ, maxX, minY, minZ);
        spawnLine(player, minX, minY, minZ, minX, minY, maxZ);
        spawnLine(player, maxX, minY, minZ, maxX, minY, maxZ);
        spawnLine(player, minX, minY, maxZ, maxX, minY, maxZ);

        spawnLine(player, minX, maxY, minZ, maxX, maxY, minZ);
        spawnLine(player, minX, maxY, minZ, minX, maxY, maxZ);
        spawnLine(player, maxX, maxY, minZ, maxX, maxY, maxZ);
        spawnLine(player, minX, maxY, maxZ, maxX, maxY, maxZ);

        spawnLine(player, minX, minY, minZ, minX, maxY, minZ);
        spawnLine(player, maxX, minY, minZ, maxX, maxY, minZ);
        spawnLine(player, minX, minY, maxZ, minX, maxY, maxZ);
        spawnLine(player, maxX, minY, maxZ, maxX, maxY, maxZ);
    }

    private void spawnLine(PlayerRef player, double x1, double y1, double z1, double x2, double y2, double z2) {
        double distance = Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2) + Math.pow(z2 - z1, 2));
        double step = 0.5;

        double x = x1;
        double y = y1;
        double z = z1;

        double deltaX = (x2 - x1) / distance;
        double deltaY = (y2 - y1) / distance;
        double deltaZ = (z2 - z1) / distance;

        Ref<EntityStore> playerRef = player.getReference();
        if (playerRef == null || !playerRef.isValid()) return;

        Store<EntityStore> store = playerRef.getStore();
        Vector3f zeroRot = new Vector3f(0, 0, 0);

        ObjectArrayList<Ref<EntityStore>> receivers = new ObjectArrayList<>();
        receivers.add(playerRef);

        for (double i = 0; i <= distance; i += step) {
            try {
                Vector3d pos = new Vector3d(x, y, z);

                ParticleUtil.spawnParticleEffect(
                        PARTICLE_NAME,
                        pos,
                        zeroRot,
                        receivers,
                        store
                );

            } catch (Exception ignored) { }

            x += deltaX * step;
            y += deltaY * step;
            z += deltaZ * step;
        }
    }
}