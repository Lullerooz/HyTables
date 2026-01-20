package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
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

public class HomeGUI extends InteractiveCustomUIPage<HomeGUI.HomeData> {

    public HomeGUI(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, HomeData.CODEC);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        builder.append("Pages/HomePage.ui");

        builder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.homes-title"));
        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));

        String uuid = playerRef.getUuid().toString();
        DataManager.UserData user = DataManager.getInstance().getUser(uuid);
        List<String> homeNames = new ArrayList<>(user.homes.keySet());

        if (homeNames.isEmpty()) {
            builder.append("#ListEntry", "Pages/HomeEntry.ui");
            builder.set("#ListEntry[0] #Line1.Text", LanguageManager.getRaw("home.none"));
            builder.set("#ListEntry[0] #Line2.Text", "/sethome <name>");
            builder.set("#ListEntry[0] #TeleportButton.Visible", false);
        } else {
            for (int i = 0; i < homeNames.size(); i++) {
                String homeName = homeNames.get(i);
                DataManager.SavedLocation loc = user.homes.get(homeName);
                String selector = "#ListEntry[" + i + "]";

                builder.append("#ListEntry", "Pages/HomeEntry.ui");

                builder.set(selector + " #Line1.Text", homeName);

                String coords = String.format("X: %d, Y: %d, Z: %d (%s)", (int)loc.x, (int)loc.y, (int)loc.z, loc.world);
                builder.set(selector + " #Line2.Text", coords);

                builder.set(selector + " #TeleportButton.Text", LanguageManager.getRaw("gui.teleport"));

                EventData data = new EventData();
                data.put("Action", "TP");
                data.put("HomeName", homeName);

                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #TeleportButton", data);
            }
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "CLOSE"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull HomeData data) {
        if ("CLOSE".equals(data.action)) {
            this.close();
            return;
        }

        if ("TP".equals(data.action) && data.homeName != null) {
            this.close();

            String uuid = playerRef.getUuid().toString();
            DataManager.UserData user = DataManager.getInstance().getUser(uuid);
            DataManager.SavedLocation loc = user.homes.get(data.homeName.toLowerCase());

            if (loc != null) {
                TeleportUtil.teleport(store, ref, loc.world, loc.x, loc.y, loc.z, (float)loc.yaw, (float)loc.pitch);
                playerRef.sendMessage(LanguageManager.getMsg("home.teleported", "%home%", data.homeName));
            } else {
                playerRef.sendMessage(LanguageManager.getMsg("home.not-exist", "%home%", ""));
            }
            this.close();
        }
    }

    public static class HomeData {
        public String action;
        public String homeName;

        public static final BuilderCodec<HomeData> CODEC = BuilderCodec.builder(HomeData.class, HomeData::new)
                .append(new KeyedCodec<String>("Action", Codec.STRING), (d, v) -> d.action = v, (d) -> d.action).add()
                .append(new KeyedCodec<String>("HomeName", Codec.STRING), (d, v) -> d.homeName = v, (d) -> d.homeName).add()
                .build();
    }
}