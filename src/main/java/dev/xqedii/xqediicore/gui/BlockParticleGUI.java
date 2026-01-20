package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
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

public class BlockParticleGUI extends InteractiveCustomUIPage<BlockParticleGUI.BPData> {

    public BlockParticleGUI(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, BPData.CODEC);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        commandBuilder.append("Pages/BlockParticlePage.ui");

        commandBuilder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.bp-title"));
        commandBuilder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));

        List<DataManager.BlockParticle> list = new ArrayList<>(DataManager.getInstance().getBlockParticles());

        for (int i = 0; i < list.size(); i++) {
            DataManager.BlockParticle bp = list.get(i);
            String selector = "#ListEntry[" + i + "]";

            commandBuilder.append("#ListEntry", "Pages/BlockParticleEntry.ui");

            String line1 = "ID: " + bp.id + " (" + (int)bp.location.x + " " + (int)bp.location.y + " " + (int)bp.location.z + ") [" + bp.interval + "s]";
            String line2 = bp.particleName;

            commandBuilder.set(selector + " #Line1.Text", line1);
            commandBuilder.set(selector + " #Line2.Text", line2);

            commandBuilder.set(selector + " #TeleportButton.Text", LanguageManager.getRaw("gui.teleport"));

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #TeleportButton", EventData.of("BpID", bp.id));
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("BpID", "CLOSE"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull BPData data) {
        if (data.bpID != null) {
            if (data.bpID.equals("CLOSE")) {
                this.close();
                return;
            }

            DataManager.BlockParticle bp = DataManager.getInstance().getBlockParticle(data.bpID);
            if (bp != null) {
                TeleportUtil.teleport(store, ref, null, bp.location);
                playerRef.sendMessage(LanguageManager.getMsg("gui.bp-teleport", "%id%", bp.id));
            }
            this.close();
        }
    }

    public static class BPData {
        public static final BuilderCodec<BPData> CODEC = BuilderCodec.builder(BPData.class, BPData::new)
                .append(new KeyedCodec<>("BpID", Codec.STRING), (d, v) -> d.bpID = v, d -> d.bpID)
                .add()
                .build();
        public String bpID;
    }
}