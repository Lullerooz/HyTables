package dev.xqedii.xqediicore.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CratePreviewGUI extends InteractiveCustomUIPage<CratePreviewGUI.CrateData> {

    private final String crateId;
    private final Random random = new Random();

    public CratePreviewGUI(@Nonnull PlayerRef playerRef, String crateId) {
        super(playerRef, CustomPageLifetime.CanDismiss, CrateData.CODEC);
        this.crateId = crateId;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        DataManager.Crate crate = DataManager.getInstance().getCrate(crateId);
        if (crate == null) { this.close(); return; }

        builder.append("Pages/CratePreview.ui");

        builder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.crate-preview-header", "%crate%", crate.displayName));

        DataManager.UserData user = DataManager.getInstance().getUser(playerRef.getUuid().toString());
        int keys = user.crateKeys.getOrDefault(crate.id.toLowerCase(), 0);

        builder.set("#KeyCount.Text", LanguageManager.getRaw("gui.crate-keys", "%amount%", keys));

        List<DataManager.SavedItem> items = crate.items;
        for (int i = 0; i < items.size(); i++) {
            DataManager.SavedItem item = items.get(i);
            String selector = "#ItemList[" + i + "]";
            String prettyName = formatName(item.material);

            builder.append("#ItemList", "Pages/CrateItemEntry.ui");
            builder.set(selector + " #ItemName.Text", prettyName);
            builder.set(selector + " #Amount.Text", "x" + item.amount);
            builder.set(selector + " #Icon.ItemId", item.material);

            String tooltip = LanguageManager.getRaw("gui.crate-tooltip", "%item%", prettyName);
            builder.set(selector + " #IconButton.TooltipText", tooltip);
        }

        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));
        builder.set("#OpenButton.Text", LanguageManager.getRaw("gui.open").toUpperCase());

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "CLOSE"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#OpenButton", EventData.of("Action", "OPEN"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull CrateData data) {
        if ("CLOSE".equals(data.action)) {
            this.close();
            return;
        }

        if ("OPEN".equals(data.action)) {
            String uuid = playerRef.getUuid().toString();
            DataManager.UserData user = DataManager.getInstance().getUser(uuid);

            int keys = user.crateKeys.getOrDefault(crateId.toLowerCase(), 0);

            if (keys <= 0) {
                playerRef.sendMessage(LanguageManager.getMsg("crates.preview-no-keys"));
                this.close();
                return;
            }

            user.crateKeys.put(crateId.toLowerCase(), keys - 1);
            DataManager.getInstance().saveUser(uuid);

            DataManager.Crate crate = DataManager.getInstance().getCrate(crateId);
            if (crate == null || crate.items.isEmpty()) {
                playerRef.sendMessage(LanguageManager.getMsg("crates.preview-empty"));
                this.close();
                return;
            }

            DataManager.SavedItem wonItem = crate.items.get(random.nextInt(crate.items.size()));

            Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
            if (playerEntity != null) {
                ItemStack stack = new ItemStack(wonItem.material, wonItem.amount);
                ItemStackTransaction tx = playerEntity.getInventory().getCombinedHotbarFirst().addItemStack(stack);

                if (tx.getRemainder() != null && !tx.getRemainder().isEmpty()) {
                    playerRef.sendMessage(LanguageManager.getMsg("general.inventory-full"));
                    this.close();
                }
            }

            if (crate.location != null) {
                String wName = crate.location.world;
                World world = Universe.get().getWorld(wName);
                if (world != null) {
                    world.execute(() -> {
                        try {
                            Vector3d pos = new Vector3d(crate.location.x + 0.5, crate.location.y + 0.5, crate.location.z + 0.5);
                            List<Ref<EntityStore>> players = new ArrayList<>();
                            for(PlayerRef p : world.getPlayerRefs()) {
                                if(p.getReference() != null) players.add(p.getReference());
                            }

                            ParticleUtil.spawnParticleEffect(
                                    "MemoryUnlock",
                                    pos,
                                    new Vector3f(0, 0, 0),
                                    players,
                                    store
                            );
                        } catch(Exception e) { e.printStackTrace(); }
                    });
                }
            }

            SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_Deployable_Totem_Heal_Despawn"), SoundCategory.UI, 1.0f, 6.0f);
            SoundUtil.playSoundEvent2dToPlayer(playerRef, SoundEvent.getAssetMap().getIndex("SFX_CHEST_LEGENDARY_OPEN"), SoundCategory.UI, 1.0f, 1.0f);

            for (PlayerRef p : Universe.get().getPlayers()) {
                p.sendMessage(LanguageManager.getMsg("crates.preview-won", "%player%", playerRef.getUsername(), "%crate%", crate.displayName, "%amount%", wonItem.amount, "%item%", formatName(wonItem.material)));
            }

            this.close();
        }
    }

    private String formatName(String mat) {
        String[] parts = mat.split("_");
        StringBuilder sb = new StringBuilder();
        int start = parts.length > 1 ? 1 : 0;
        for (int i = start; i < parts.length; i++) {
            String part = parts[i].toLowerCase();
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
            if (i < parts.length - 1) sb.append(" ");
        }
        return sb.toString();
    }

    public static class CrateData {
        public String action;
        public static final BuilderCodec<CrateData> CODEC = BuilderCodec.builder(CrateData.class, CrateData::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add().build();
    }
}