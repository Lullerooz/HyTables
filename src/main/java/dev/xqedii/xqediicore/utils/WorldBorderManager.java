package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import dev.xqedii.xqediicore.events.SpawnTeleportEvent;

import java.util.concurrent.TimeUnit;

public class WorldBorderManager implements Runnable {

    public void start() {
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(this, 2000, 200, TimeUnit.MILLISECONDS);
    }

    @Override
    public void run() {
        try {
            Universe universe = Universe.get();
            if (universe == null) return;

            for (World world : universe.getWorlds().values()) {
                world.execute(() -> checkWorld(world));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void checkWorld(World world) {
        double borderSize = DataManager.getInstance().getWorldBorder();
        double limit = borderSize / 2.0;
        double hardLimit = limit + 50.0;

        for (PlayerRef player : world.getPlayerRefs()) {
            if (player.getReference() == null || !player.getReference().isValid()) continue;

            TransformComponent transform = player.getReference().getStore().getComponent(player.getReference(), TransformComponent.getComponentType());
            if (transform == null) continue;

            Vector3d pos = transform.getPosition();

            if (world.getName().equalsIgnoreCase("spawn")) {
                if (pos.y < 20) {
                    DataManager.SavedLocation spawn = DataManager.getInstance().getSpawn();
                    if (spawn != null) {
                        TeleportUtil.teleportToSpawn(player, spawn);
                        SpawnTeleportEvent.playSpawnParticle(player.getReference().getStore(), player.getReference());
                        SoundUtil.playSoundEvent2dToPlayer(
                                player,
                                SoundEvent.getAssetMap().getIndex("SFX_PORTAL_NEUTRAL_OPEN"),
                                SoundCategory.UI
                        );
                        player.sendMessage(LanguageManager.getMsg("general.void-fall"));
                        continue;
                    }
                }
            }
            boolean outsideSoft = Math.abs(pos.x) > limit || Math.abs(pos.z) > limit;

            if (DataManager.getInstance().hasPermission(player.getUuid().toString(), "xqediicore.border.bypass")) {
                continue;
            }

            if (outsideSoft) {
                boolean outsideHard = Math.abs(pos.x) > hardLimit || Math.abs(pos.z) > hardLimit;

                if (outsideHard) {
                    DataManager.SavedLocation spawn = DataManager.getInstance().getSpawn();
                    if (spawn != null) {
                        TeleportUtil.teleportToSpawn(player, spawn);
                        player.sendMessage(LanguageManager.getMsg("worldborder.far"));
                    } else {
                        pushBack(player, transform, limit, world.getName());
                    }
                } else {
                    pushBack(player, transform, limit, world.getName());
                    player.sendMessage(LanguageManager.getMsg("worldborder.reached"));
                }
            }
        }
    }

    private void pushBack(PlayerRef player, TransformComponent transform, double limit, String worldName) {
        Vector3d pos = transform.getPosition();

        double newX = pos.x;
        double newZ = pos.z;
        double safeMargin = 3.0;

        if (pos.x > limit) newX = limit - safeMargin;
        else if (pos.x < -limit) newX = -limit + safeMargin;

        if (pos.z > limit) newZ = limit - safeMargin;
        else if (pos.z < -limit) newZ = -limit + safeMargin;

        float yaw = 0;
        float pitch = 0;
        HeadRotation headRot = player.getReference().getStore().getComponent(player.getReference(), HeadRotation.getComponentType());
        if (headRot != null) {
            yaw = headRot.getRotation().getYaw();
            pitch = headRot.getRotation().getPitch();
        }

        TeleportUtil.teleport(
                player.getReference().getStore(),
                player.getReference(),
                worldName,
                newX,
                pos.y,
                newZ,
                yaw,
                pitch
        );
    }
}