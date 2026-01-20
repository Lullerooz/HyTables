package dev.xqedii.xqediicore.events;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.console.ConsoleSender;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.EventTitleUtil;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class AfkSystem implements Runnable {

    private final Map<UUID, AfkSession> sessions = new ConcurrentHashMap<>();

    public void start() {
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(this, 1000, 1000, TimeUnit.MILLISECONDS);
    }

    @Override
    public void run() {
        try {
            DataManager dm = DataManager.getInstance();
            DataManager.AfkConfig config = dm.afkConfig;

            String targetRegionName = config.regionName;

            for (World world : Universe.get().getWorlds().values()) {
                world.execute(() -> {
                    for (PlayerRef player : world.getPlayerRefs()) {
                        if (player == null) continue;

                        UUID uuid = player.getUuid();

                        boolean isInRegion = checkIfInSpecificRegion(world, player, targetRegionName);

                        if (isInRegion) {
                            handlePlayerInRegion(player, uuid, config);
                        } else {
                            handlePlayerOutOfRegion(player, uuid);
                        }
                    }
                });
            }

            cleanUpOfflinePlayers();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean checkIfInSpecificRegion(World world, PlayerRef player, String regionName) {
        if (world == null || player == null) return false;

        Ref<EntityStore> ref = world.getEntityStore().getRefFromUUID(player.getUuid());

        if (ref == null || !ref.isValid()) return false;

        Store<EntityStore> store = world.getEntityStore().getStore();
        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());

        if (transform == null) return false;

        Vector3d pos = transform.getPosition();

        DataManager.Region targetRegion = DataManager.getInstance().getRegion(regionName);

        if (targetRegion == null) return false;

        return pos.x >= targetRegion.min.x && pos.x <= targetRegion.max.x &&
                pos.y >= targetRegion.min.y && pos.y <= targetRegion.max.y &&
                pos.z >= targetRegion.min.z && pos.z <= targetRegion.max.z &&
                world.getName().equals(targetRegion.min.world);
    }

    private void handlePlayerInRegion(PlayerRef player, UUID uuid, DataManager.AfkConfig config) {
        AfkSession session = sessions.get(uuid);

        if (session == null) {
            session = new AfkSession(config.timeSeconds);
            sessions.put(uuid, session);
            sendAfkTitle(player, session.timeLeft, 0.3f, 0.0f, 2.0f);
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_ROTATE_PITCH_DEFAULT"), SoundCategory.UI);
        } else {
            session.timeLeft--;

            if (session.timeLeft <= 0) {
                giveReward(player, config);

                session.timeLeft = config.timeSeconds;
            }

            sendAfkTitle(player, session.timeLeft, 0.0f, 0.0f, 1.2f);
        }
    }

    private void handlePlayerOutOfRegion(PlayerRef player, UUID uuid) {
        AfkSession session = sessions.remove(uuid);
        if (session != null) {
            sendAfkTitle(player, session.timeLeft, 0.0f, 0.3f, 0f);
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_ROTATE_YAW_DEFAULT"), SoundCategory.UI);
        }
    }

    private void sendAfkTitle(PlayerRef player, int secondsLeft, float fadeIn, float fadeOut, float duration) {
        String timeString = formatTime(secondsLeft);
        EventTitleUtil.hideEventTitleFromPlayer(player, 0.0f);
        String rawTitleText = dev.xqedii.xqediicore.utils.LanguageManager.getRaw("general.afk-area");
        EventTitleUtil.showEventTitleToPlayer(
                player,
                Message.raw(rawTitleText),
                Message.raw(timeString),
                true,
                null,
                duration,
                fadeIn,
                fadeOut
        );
    }

    private void giveReward(PlayerRef player, DataManager.AfkConfig config) {
        boolean receivedAny = false;

        for (DataManager.AfkDrop drop : config.drops) {
            double roll = ThreadLocalRandom.current().nextDouble(100.0);

            if (roll <= drop.chance) {
                String cmd = drop.command.replace("%player%", player.getUsername());
                CommandManager.get().handleCommand(ConsoleSender.INSTANCE, cmd);

                if (drop.message != null && !drop.message.isEmpty()) {
                    player.sendMessage(ColorUtil.colorize(drop.message));
                }

                receivedAny = true;
            }
        }

        if (receivedAny) {
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_Workbench_Upgrade_Complete_Default"), SoundCategory.UI);
        } else {
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_WOOD_BREAK"), SoundCategory.UI);

            String noRewardMsg = config.noRewardMessage;
            if (noRewardMsg != null && !noRewardMsg.isEmpty()) {
                player.sendMessage(ColorUtil.colorize(noRewardMsg));
            }
        }
    }

    private String formatTime(int totalSeconds) {
        int m = totalSeconds / 60;
        int s = totalSeconds % 60;
        return String.format("%dm %02ds", m, s);
    }

    private void cleanUpOfflinePlayers() {
        Iterator<Map.Entry<UUID, AfkSession>> it = sessions.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, AfkSession> entry = it.next();
            boolean isOnline = false;
            for(PlayerRef p : Universe.get().getPlayers()) {
                if(p.getUuid().equals(entry.getKey())) {
                    isOnline = true;
                    break;
                }
            }
            if (!isOnline) {
                it.remove();
            }
        }
    }

    private static class AfkSession {
        int timeLeft;
        public AfkSession(int startTime) {
            this.timeLeft = startTime;
        }
    }
}