package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

public class SetupCommand extends AbstractPlayerCommand {

    public SetupCommand(String name) {
        super(name, "XqediiCore setup and configuration");
        requirePermission("xqediicore.setup");
        setAllowsExtraArguments(true);

        this.addSubCommand(new ReloadSubCommand());
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        player.sendMessage(ColorUtil.colorize(""));
        player.sendMessage(ColorUtil.colorize(" &#00f418&lXqedii Core &7- &fSetup"));
        player.sendMessage(ColorUtil.colorize("  &#00f418o &f/xqcore reload &3- &7Reload config & ranks"));
        player.sendMessage(ColorUtil.colorize(""));
    }

    public static class ReloadSubCommand extends AbstractPlayerCommand {
        public ReloadSubCommand() {
            super("reload", "Reloads all configurations");
            requirePermission("xqediicore.corereload");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            try {
                long start = System.currentTimeMillis();
                dev.xqedii.xqediicore.utils.LanguageManager.getInstance().load();
                DataManager.getInstance().reloadAll();

                long time = System.currentTimeMillis() - start;
                player.sendMessage(LanguageManager.getMsg("general.reload-success-time", "%time%", time));
            } catch (Exception e) {
                player.sendMessage(LanguageManager.getMsg("general.reload-fail"));
                e.printStackTrace();
            }
        }
    }
}