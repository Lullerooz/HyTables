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
import dev.xqedii.xqediicore.shop.ShopManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class ShopGUI extends InteractiveCustomUIPage<ShopGUI.ShopData> {

    public ShopGUI(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, ShopData.CODEC);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder builder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        builder.append("Pages/ShopList.ui");

        builder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.shop-cat-title"));
        builder.set("#PrevButton.Text", LanguageManager.getRaw("gui.previous"));
        builder.set("#NextButton.Text", LanguageManager.getRaw("gui.next"));
        builder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));

        builder.set("#PrevButton.Visible", false);
        builder.set("#NextButton.Visible", false);

        List<ShopManager.ShopCategory> cats = new ArrayList<>(ShopManager.getInstance().getCategories());

        for (int i = 0; i < cats.size(); i++) {
            ShopManager.ShopCategory cat = cats.get(i);
            String selector = "#ItemList[" + i + "]";

            builder.append("#ItemList", "Pages/ShopCategoryEntry.ui");
            builder.set(selector + " #CatName.Text", cat.title);
            builder.set(selector + " #Icon.ItemId", cat.icon);

            builder.set(selector + " #OpenButton.Text", LanguageManager.getRaw("gui.open"));

            EventData data = new EventData();
            data.put("Action", "OPEN_CAT");
            data.put("CatId", cat.id);

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #OpenButton", data);
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of("Action", "CLOSE"));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull ShopData data) {
        Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
        if (playerEntity == null) return;

        if ("CLOSE".equals(data.action)) {
            this.close();
        } else if ("OPEN_CAT".equals(data.action)) {
            playerEntity.getPageManager().openCustomPage(ref, store, new ShopItemsGUI(playerRef, data.catId, 1));
        }
    }

    public static class ShopData {
        public String action;
        public String catId;

        public static final BuilderCodec<ShopData> CODEC = BuilderCodec.builder(ShopData.class, ShopData::new)
                .append(new KeyedCodec<String>("Action", Codec.STRING), (ShopData d, String v) -> d.action = v, (ShopData d) -> d.action).add()
                .append(new KeyedCodec<String>("CatId", Codec.STRING), (ShopData d, String v) -> d.catId = v, (ShopData d) -> d.catId).add()
                .build();
    }
}