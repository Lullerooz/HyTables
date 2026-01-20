package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;

import java.util.concurrent.CompletableFuture;

public class AutoRtpCommand extends AbstractPlayerCommand {

    public AutoRtpCommand() {
        super("autortp", "Automatically RTP to the furthest allowed location");
        requirePermission("xqediicore.autortp");
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
        if (!playerRef.isValid()) return;

        String uuid = playerRef.getUuid().toString();
        DataManager dm = DataManager.getInstance();

        String bestType = null;
        if (dm.hasPermission(uuid, "xqediicore.rtp.emerald")) {
            bestType = "emerald";
        } else if (dm.hasPermission(uuid, "xqediicore.rtp.gold")) {
            bestType = "gold";
        } else if (dm.hasPermission(uuid, "xqediicore.rtp.default")) {
            bestType = "default";
        }

        if (bestType == null) {
            playerRef.sendMessage(LanguageManager.getMsg("autortp.no-perm"));
            return;
        }

        boolean bypass = dm.hasPermission(uuid, "xqediicore.rtp.cooldown.bypass");
        long cooldownEnd = dm.rtpCooldowns.getOrDefault(uuid, 0L);
        long remaining = cooldownEnd - System.currentTimeMillis();

        if (remaining > 0 && !bypass) {
            long seconds = (remaining / 1000) + 1;
            playerRef.sendMessage(LanguageManager.getMsg("autortp.cooldown", "%time%", seconds));
            return;
        }

        int range = dm.getRtpRange(bestType);
        String worldName = dm.getRtpWorld();
        String typeDisplayName = bestType.substring(0, 1).toUpperCase() + bestType.substring(1);

        playerRef.sendMessage(LanguageManager.getMsg("autortp.searching", "%tier%", typeDisplayName));

        String finalBestType = bestType;

        CompletableFuture.supplyAsync(() -> TeleportUtil.findSafeLocation(worldName, range))
                .thenAccept(loc -> {
                    if (loc != null) {
                        if (playerRef.isValid()) {
                            World currentWorld = playerRef.getReference().getStore().getExternalData().getWorld();

                            currentWorld.execute(() -> {
                                if (!playerRef.isValid()) return;

                                TeleportUtil.teleport(playerRef.getReference().getStore(), playerRef.getReference(), loc.world, loc);
                                TeleportUtil.playRtpEffect(playerRef, loc.world, loc);

                                int cooldownSec = dm.getRtpCooldown();
                                dm.rtpCooldowns.put(uuid, System.currentTimeMillis() + (cooldownSec * 1000L));

                                playerRef.sendMessage(LanguageManager.getMsg("autortp.success", "%tier%", finalBestType, "%x%", (int)loc.x, "%y%", (int)loc.y, "%z%", (int)loc.z));
                                SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_PORTAL_NEUTRAL_OPEN"), SoundCategory.UI);
                            });
                        }
                    } else {
                        playerRef.sendMessage(LanguageManager.getMsg("autortp.fail"));
                    }
                });
    }
}