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
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.LinkUtil;

public class InfoCommands {

    public static class StoreCommand extends AbstractPlayerCommand {
        public StoreCommand() {
            super("store", "Show store link");
            requirePermission("xqediicore.storeinfo");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            player.sendMessage(LanguageManager.getMsg("general.empty"));
            player.sendMessage(LanguageManager.getMsg("info.store-header"));
            player.sendMessage(LanguageManager.getMsg("info.store-desc"));

            String rawLinkMsg = LanguageManager.getRaw("info.store-link");
            player.sendMessage(LinkUtil.parseWithLinks(rawLinkMsg));

            player.sendMessage(LanguageManager.getMsg("general.empty"));
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_CREATIVE_PLAY_EYEDROPPER_SELECT"), SoundCategory.UI);
        }
    }

    public static class DiscordCommand extends AbstractPlayerCommand {
        public DiscordCommand() {
            super("discord", "Show discord link");
            requirePermission("xqediicore.discordinfo");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            player.sendMessage(LanguageManager.getMsg("general.empty"));
            player.sendMessage(LanguageManager.getMsg("info.discord-header"));
            player.sendMessage(LanguageManager.getMsg("info.discord-desc"));

            String rawLinkMsg = LanguageManager.getRaw("info.discord-link");
            player.sendMessage(LinkUtil.parseWithLinks(rawLinkMsg));

            player.sendMessage(LanguageManager.getMsg("general.empty"));
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_CREATIVE_PLAY_EYEDROPPER_SELECT"), SoundCategory.UI);
        }
    }

    public static class KeysCommand extends AbstractPlayerCommand {
        public KeysCommand() {
            super("keys", "Show keys info");
            requirePermission("xqediicore.keysinfo");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            player.sendMessage(LanguageManager.getMsg("general.empty"));
            player.sendMessage(LanguageManager.getMsg("info.keys-header"));
            player.sendMessage(LanguageManager.getMsg("info.keys-desc"));

            String rawLinkMsg = LanguageManager.getRaw("info.store-link");
            player.sendMessage(LinkUtil.parseWithLinks(rawLinkMsg));

            player.sendMessage(LanguageManager.getMsg("general.empty"));
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_CREATIVE_PLAY_EYEDROPPER_SELECT"), SoundCategory.UI);
        }
    }
}