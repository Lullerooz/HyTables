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
import dev.xqedii.xqediicore.commands.KitCommands;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class KitGUI extends InteractiveCustomUIPage<KitGUI.KitPageData> {

    public KitGUI(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, KitPageData.CODEC);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        commandBuilder.append("Pages/KitPage.ui");

        commandBuilder.set("#HeaderTitle.Text", LanguageManager.getRaw("gui.kits-title"));
        commandBuilder.set("#CloseButton.Text", LanguageManager.getRaw("gui.close"));

        List<DataManager.Kit> kits = new ArrayList<>(DataManager.getInstance().getKits());

        // Legacy ordering (pre-medieval rebrand).
        // If a kit has an explicit 'order' field in kits.yml, that takes precedence.
        List<String> legacySortOrder = Arrays.asList("member", "gold", "diamond", "emerald", "netherite");
        kits.sort(Comparator
                .comparingInt((DataManager.Kit k) -> {
                    if (k.order != null) return k.order;
                    int index = legacySortOrder.indexOf(k.name.toLowerCase());
                    return index == -1 ? 1000 : index;
                })
                .thenComparing(k -> k.name.toLowerCase())
        );

        String uuid = playerRef.getUuid().toString();
        DataManager.UserData userData = DataManager.getInstance().getUser(uuid);

        boolean isAdmin = DataManager.getInstance().hasPermission(uuid, "*");

        for (int i = 0; i < kits.size(); i++) {
            DataManager.Kit kit = kits.get(i);
            String selector = "#KitList[" + i + "]";

            String rawName = kit.name;

            // Display label priority:
            // 1) kits.yml -> displayName
            // 2) derived from name (strip leading numeric prefixes like "01_" and title-case)
            String displayName = (kit.displayName != null && !kit.displayName.trim().isEmpty())
                    ? kit.displayName.trim()
                    : prettifyKitName(rawName);

            commandBuilder.append("#KitList", "Pages/KitEntry.ui");
            commandBuilder.set(selector + " #KitName.Text", displayName);

            commandBuilder.set(selector + " #ClaimButton.Text", LanguageManager.getRaw("gui.claim"));

            long lastUsed = userData.kitCooldowns.getOrDefault(kit.name.toLowerCase(), 0L);
            long cooldownEnd = lastUsed + (kit.cooldown * 1000);
            long remainingMillis = cooldownEnd - System.currentTimeMillis();
            boolean onCooldown = remainingMillis > 0;

            // Permission check:
            // kits.yml -> permissionKey (recommended when using numeric prefixes or legacy names)
            // fallback -> kit.name
            String permKey = (kit.permissionKey != null && !kit.permissionKey.trim().isEmpty())
                    ? kit.permissionKey.trim()
                    : kit.name;
            String permNode = "xqediicore.kitaccess." + permKey;
            boolean hasPerm = DataManager.getInstance().hasPermission(uuid, permNode);

            String statusText;
            String color;
            boolean buttonDisabled;

            if (isAdmin) {
                statusText = LanguageManager.getRaw("gui.kits-admin");
                color = "#55FF55";
                buttonDisabled = false;

            } else if (!hasPerm) {
                statusText = LanguageManager.getRaw("gui.kits-locked");
                color = "#FF5555";
                buttonDisabled = true;

            } else if (onCooldown) {
                long secondsLeft = remainingMillis / 1000;
                String timeStr = formatTime(secondsLeft);
                statusText = LanguageManager.getRaw("gui.kit-cooldown", "%time%", timeStr);

                color = "#FFAA00";
                buttonDisabled = true;

            } else {
                statusText = LanguageManager.getRaw("gui.kits-available");
                color = "#55FF55";
                buttonDisabled = false;
            }

            commandBuilder.set(selector + " #Status.Text", statusText);
            commandBuilder.set(selector + " #Status.Style.TextColor", color);

            commandBuilder.set(selector + " #ClaimButton.Visible", true);
            commandBuilder.set(selector + " #ClaimButton.Disabled", buttonDisabled);

            if (!buttonDisabled) {
                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #ClaimButton", EventData.of("KitName", kit.name));
            }
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton",
                EventData.of("KitName", "CLOSE_ACTION"));
    }

    private String formatTime(long totalSeconds) {
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();

        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");

        if (days == 0 && hours == 0 && minutes == 0) {
            sb.append(seconds).append("s");
        }

        return sb.toString().trim();
    }

    /**
     * Converts a kit id into a clean display label.
     * Examples:
     *  - "gold" -> "Gold"
     *  - "01_peasant" -> "Peasant"
     *  - "starter_kit" -> "Starter kit"
     */
    private String prettifyKitName(String raw) {
        if (raw == null) return "";

        // Strip common ordering prefixes like "01_" or "01-".
        String s = raw.trim();
        s = s.replaceFirst("^\\d{1,3}[_-]+", "");

        if (s.isEmpty()) return "";

        // Replace separators with spaces.
        s = s.replace('_', ' ').replace('-', ' ');

        // Title-case first character, lower-case the rest.
        String lower = s.toLowerCase();
        return lower.substring(0, 1).toUpperCase() + lower.substring(1);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull KitPageData data) {
        if (data.kitName != null) {
            if (data.kitName.equals("CLOSE_ACTION")) {
                this.close();
                return;
            }

            KitCommands.claimKit(this.playerRef, store, ref, data.kitName);
            this.close();
        }
    }

    public static class KitPageData {
        public static final BuilderCodec<KitPageData> CODEC = BuilderCodec.builder(KitPageData.class, KitPageData::new)
                .append(new KeyedCodec<>("KitName", Codec.STRING), (d, v) -> d.kitName = v, d -> d.kitName)
                .add()
                .build();

        public String kitName;
    }
}