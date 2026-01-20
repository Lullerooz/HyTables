package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class RtpGUI extends InteractiveCustomUIPage<RtpGUI.RtpData> {

    public RtpGUI(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, RtpData.CODEC);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        builder.append("Pages/RtpPage.ui");
        builder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.rtp-title"));
        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));

        String uuid = playerRef.getUuid().toString();
        DataManager dm = DataManager.getInstance();

        long cooldownEnd = dm.rtpCooldowns.getOrDefault(uuid, 0L);
        long remaining = cooldownEnd - System.currentTimeMillis();
        boolean onCooldown = remaining > 0;

        if (dm.hasPermission(uuid, "xqediicore.rtp.cooldown.bypass")) {
            onCooldown = false;
        }

        addTier(builder, eventBuilder, 0, LanguageManager.getRaw("autortp.default"), "default", "#AAAAAA", onCooldown, remaining);
        addTier(builder, eventBuilder, 1, LanguageManager.getRaw("autortp.gold"), "gold", "#FFAA00", onCooldown, remaining);
        addTier(builder, eventBuilder, 2, LanguageManager.getRaw("autortp.emerald"), "emerald", "#55FF55", onCooldown, remaining);

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Type", "CLOSE"));
    }

    private void addTier(UICommandBuilder builder, UIEventBuilder eventBuilder, int index, String displayName, String configName, String color, boolean onCooldown, long remainingMs) {
        String selector = "#RtpList[" + index + "]";

        int range = DataManager.getInstance().getRtpRange(configName);
        String uuid = playerRef.getUuid().toString();
        boolean hasPerm = DataManager.getInstance().hasPermission(uuid, "xqediicore.rtp." + configName);

        if (!hasPerm || onCooldown) {
            builder.append("#RtpList", "Pages/RtpEntryLocked.ui");
        } else {
            builder.append("#RtpList", "Pages/RtpEntry.ui");
        }

        builder.set(selector + " #TierName.Text", LanguageManager.getRaw("gui.rtp-tier-format", "%tier%", displayName));

        if (hasPerm && !onCooldown) {
            builder.set(selector + " #TierName.Style.TextColor", color);
        }

        builder.set(selector + " #TierRange.Text", LanguageManager.getRaw("gui.rtp-range", "%range%", range));

        String btnSelector = selector + " #TeleportButton";

        if (!hasPerm) {
            builder.set(btnSelector + ".Text", LanguageManager.getRaw("gui.rtp-locked"));
        } else if (onCooldown) {
            long seconds = (remainingMs / 1000) + 1;
            builder.set(btnSelector + ".Text", LanguageManager.getRaw("gui.rtp-cooldown-short", "%time%", seconds));
        } else {
            builder.set(btnSelector + ".Text", LanguageManager.getRaw("gui.rtp-teleport"));
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, btnSelector, EventData.of("Type", configName));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull RtpData data) {
        if (data.type == null) return;
        if (data.type.equals("CLOSE")) {
            this.close();
            return;
        }

        String uuid = playerRef.getUuid().toString();
        DataManager dm = DataManager.getInstance();

        String permNode = "xqediicore.rtp." + data.type;
        if (!dm.hasPermission(uuid, permNode)) {
            this.close();
            playerRef.sendMessage(LanguageManager.getMsg("autortp.no-perm"));
            return;
        }

        boolean bypass = dm.hasPermission(uuid, "xqediicore.rtp.cooldown.bypass");
        long cooldownEnd = dm.rtpCooldowns.getOrDefault(uuid, 0L);
        long remaining = cooldownEnd - System.currentTimeMillis();

        if (remaining > 0 && !bypass) {
            this.close();
            long seconds = (remaining / 1000) + 1;
            playerRef.sendMessage(LanguageManager.getMsg("autortp.cooldown", "%time%", seconds));
            return;
        }

        this.close();

        int range = dm.getRtpRange(data.type);
        String worldName = dm.getRtpWorld();

        playerRef.sendMessage(LanguageManager.getMsg("autortp.searching", "%tier%", "selected"));
        SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_DROP_WEAPONS_WAND"), SoundCategory.UI);

        CompletableFuture.supplyAsync(() -> TeleportUtil.findSafeLocation(worldName, range))
                .thenAccept(loc -> {
                    if (loc != null) {
                        if (!playerRef.isValid() || playerRef.getReference() == null) return;

                        Ref<EntityStore> playerEntityRef = playerRef.getReference();
                        if (!playerEntityRef.isValid()) return;

                        Store<EntityStore> entityStore = playerEntityRef.getStore();
                        World currentWorld = entityStore.getExternalData().getWorld();

                        if (currentWorld == null) return;

                        HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
                            currentWorld.execute(() -> {
                                try {
                                    if (!playerRef.isValid()) return;

                                    Ref<EntityStore> freshRef = playerRef.getReference();
                                    if (freshRef == null || !freshRef.isValid()) return;

                                    TeleportUtil.teleport(freshRef.getStore(), freshRef, loc.world, loc);
                                    TeleportUtil.playRtpEffect(playerRef, loc.world, loc);

                                    int cooldownSec = dm.getRtpCooldown();
                                    dm.rtpCooldowns.put(uuid, System.currentTimeMillis() + (cooldownSec * 1000L));

                                    playerRef.sendMessage(LanguageManager.getMsg("autortp.success", "%tier%", data.type, "%x%", (int)loc.x, "%y%", (int)loc.y, "%z%", (int)loc.z));
                                    SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_PORTAL_NEUTRAL_OPEN"), SoundCategory.UI);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            });
                        }, 100, TimeUnit.MILLISECONDS);

                    } else {
                        playerRef.sendMessage(LanguageManager.getMsg("autortp.fail"));
                        SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_DUCK_ALERTED"), SoundCategory.UI);
                    }
                });
    }

    public static class RtpData {
        public static final BuilderCodec<RtpData> CODEC = BuilderCodec.builder(RtpData.class, RtpData::new)
                .append(new KeyedCodec<>("Type", Codec.STRING), (d, v) -> d.type = v, d -> d.type)
                .add()
                .build();
        public String type;
    }
}