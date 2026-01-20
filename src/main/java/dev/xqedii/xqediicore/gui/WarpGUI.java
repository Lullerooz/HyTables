package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class WarpGUI extends InteractiveCustomUIPage<WarpGUI.WarpData> {

    public WarpGUI(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, WarpData.CODEC);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        builder.append("Pages/WarpPage.ui");
        builder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.warps-title"));
        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));

        List<String> warpNames = new ArrayList<>(DataManager.getInstance().warps.keySet());

        if (warpNames.isEmpty()) {
            builder.append("#ListEntry", "Pages/WarpEntry.ui");
            builder.set("#ListEntry[0] #Line1.Text", LanguageManager.getRaw("warp.none"));
            builder.set("#ListEntry[0] #Line2.Text", LanguageManager.getRaw("gui.warp-empty-desc"));
            builder.set("#ListEntry[0] #TeleportButton.Visible", false);
        } else {
            for (int i = 0; i < warpNames.size(); i++) {
                String warpName = warpNames.get(i);
                String selector = "#ListEntry[" + i + "]";

                String displayName = warpName;
                if (!warpName.isEmpty()) {
                    displayName = Character.toUpperCase(warpName.charAt(0)) + warpName.substring(1).toLowerCase();
                }

                builder.append("#ListEntry", "Pages/BlockParticleEntry.ui");

                builder.set(selector + " #Line1.Text", displayName);
                builder.set(selector + " #Line2.Text", LanguageManager.getRaw("gui.warp-desc", "%name%", displayName));

                builder.set(selector + " #TeleportButton.Text", LanguageManager.getRaw("gui.teleport"));

                EventData data = new EventData();
                data.put("Action", "TP");
                data.put("WarpName", warpName);

                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #TeleportButton", data);
            }
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "CLOSE"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull WarpData data) {
        if ("CLOSE".equals(data.action)) {
            this.close();
            return;
        }

        if ("TP".equals(data.action) && data.warpName != null) {
            this.close();

            DataManager.SavedLocation loc = DataManager.getInstance().getWarp(data.warpName);

            if (loc != null) {
                HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
                    TeleportUtil.teleport(store, ref, loc.world, loc.x, loc.y, loc.z, (float)loc.yaw, (float)loc.pitch);
                    playerRef.sendMessage(LanguageManager.getMsg("warp.teleported", "%name%", data.warpName));
                }, 50, TimeUnit.MILLISECONDS);

            } else {
                playerRef.sendMessage(LanguageManager.getMsg("warp.not-found", "%name%", ""));
            }
        }
    }

    public static class WarpData {
        public String action;
        public String warpName;

        public static final BuilderCodec<WarpData> CODEC = BuilderCodec.builder(WarpData.class, WarpData::new)
                .append(new KeyedCodec<String>("Action", Codec.STRING), (d, v) -> d.action = v, (d) -> d.action).add()
                .append(new KeyedCodec<String>("WarpName", Codec.STRING), (d, v) -> d.warpName = v, (d) -> d.warpName).add()
                .build();
    }
}