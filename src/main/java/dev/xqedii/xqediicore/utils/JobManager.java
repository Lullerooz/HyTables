package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class JobManager {
    private static final JobManager INSTANCE = new JobManager();
    public static JobManager getInstance() { return INSTANCE; }

    private final Map<UUID, EarningSession> earnings = new ConcurrentHashMap<>();
    private final Map<UUID, Vector3d> lastPositions = new ConcurrentHashMap<>();

    private static class EarningSession {
        long windowStart;
        double amount;
        EarningSession(long start, double amount) { this.windowStart = start; this.amount = amount; }
    }

    public void handleAction(PlayerRef player, String requiredJob) {
        if (player == null) return;
        String uuid = player.getUuid().toString();
        DataManager.UserData data = DataManager.getInstance().getUser(uuid);

        if (!data.job.equalsIgnoreCase(requiredJob)) {
            return;
        }

        long now = System.currentTimeMillis();
        EarningSession session = earnings.getOrDefault(player.getUuid(), new EarningSession(now, 0));

        if (now - session.windowStart > 5000) {
            session.windowStart = now;
            session.amount = 0;
        }

        if (session.amount >= 1.0) {
            earnings.put(player.getUuid(), session);
            return;
        }

        double reward = DataManager.getInstance().getJobRate(requiredJob);

        session.amount += reward;
        earnings.put(player.getUuid(), session);

        data.balance += reward;
        DataManager.getInstance().saveUser(uuid);
    }

    public void runExplorerTask() {
        for (World world : Universe.get().getWorlds().values()) {
            world.execute(() -> {
                for (PlayerRef p : world.getPlayerRefs()) {
                    if (!p.isValid() || p.getReference() == null) continue;

                    String uuidStr = p.getUuid().toString();
                    String currentJob = DataManager.getInstance().getUser(uuidStr).job;

                    if (!currentJob.equalsIgnoreCase("Explorer")) {
                        lastPositions.remove(p.getUuid());
                        continue;
                    }

                    TransformComponent transform = p.getReference().getStore().getComponent(p.getReference(), TransformComponent.getComponentType());

                    if (transform != null) {
                        Vector3d currentPos = transform.getPosition();
                        Vector3d lastPos = lastPositions.get(p.getUuid());

                        if (lastPos != null) {
                            double dist = currentPos.distanceTo(lastPos);

                            if (dist >= 10.0) {
                                handleAction(p, "Explorer");
                                lastPositions.put(p.getUuid(), new Vector3d(currentPos.x, currentPos.y, currentPos.z));
                            }
                        } else {
                            lastPositions.put(p.getUuid(), new Vector3d(currentPos.x, currentPos.y, currentPos.z));
                        }
                    }
                }
            });
        }
    }
}