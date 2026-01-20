package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

public class MsgCommands {

    public static class MsgCommand extends AbstractPlayerCommand {
        public MsgCommand() {
            super("msg", "Send private message");
            requirePermission("xqediicore.msg");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef sender, World w) {
            String[] args = ctx.getInputString().split(" ");

            if (args.length < 3) {
                sender.sendMessage(LanguageManager.getMsg("msg.usage"));
                return;
            }

            String targetName = args[1];

            PlayerRef target = null;
            for (PlayerRef p : Universe.get().getPlayers()) {
                if (p.getUsername().equalsIgnoreCase(targetName)) {
                    target = p;
                    break;
                }
            }

            if (target == null) {
                sender.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                return;
            }

            if (target.getUuid().equals(sender.getUuid())) {
                sender.sendMessage(LanguageManager.getMsg("msg.self"));
                return;
            }

            DataManager.UserData targetData = DataManager.getInstance().getUser(target.getUuid().toString());

            if (!targetData.msgEnabled) {
                sender.sendMessage(LanguageManager.getMsg("msg.disabled"));
                return;
            }

            if (targetData.ignoredPlayers.contains(sender.getUuid().toString())) {
                sender.sendMessage(LanguageManager.getMsg("msg.ignoring"));
                return;
            }

            StringBuilder sb = new StringBuilder();
            for (int i = 2; i < args.length; i++) {
                sb.append(args[i]).append(" ");
            }
            String message = sb.toString().trim();

            sender.sendMessage(LanguageManager.getMsg("msg.format-to", "%target%", target.getUsername(), "%msg%", message));
            target.sendMessage(LanguageManager.getMsg("msg.format-from", "%sender%", sender.getUsername(), "%msg%", message));
        }
    }

    public static class IgnoreCommand extends AbstractPlayerCommand {
        public IgnoreCommand() {
            super("ignore", "Ignore a player");
            requirePermission("xqediicore.ignore");
        }

        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef sender, World w) {
            String[] args = ctx.getInputString().split(" ");
            if (args.length < 2) {
                sender.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/ignore <player>"));
                return;
            }

            String targetName = args[1];

            PlayerRef target = null;
            for (PlayerRef p : Universe.get().getPlayers()) {
                if (p.getUsername().equalsIgnoreCase(targetName)) {
                    target = p;
                    break;
                }
            }

            if (target == null) {
                sender.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                return;
            }

            if (target.getUuid().equals(sender.getUuid())) {
                sender.sendMessage(LanguageManager.getMsg("msg.ignore-self"));
                return;
            }

            DataManager.UserData userData = DataManager.getInstance().getUser(sender.getUuid().toString());
            String targetUUID = target.getUuid().toString();

            if (userData.ignoredPlayers.contains(targetUUID)) {
                userData.ignoredPlayers.remove(targetUUID);
                sender.sendMessage(LanguageManager.getMsg("msg.ignore-removed", "%player%", target.getUsername()));
            } else {
                userData.ignoredPlayers.add(targetUUID);
                sender.sendMessage(LanguageManager.getMsg("msg.ignore-added", "%player%", target.getUsername()));
            }
            DataManager.getInstance().saveUser(sender.getUuid().toString());
        }
    }

    public static class MsgToggleCommand extends AbstractPlayerCommand {
        public MsgToggleCommand() {
            super("msgtoggle", "Toggle private messages");
            requirePermission("xqediicore.msgtoggle");
        }

        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef sender, World w) {
            DataManager.UserData userData = DataManager.getInstance().getUser(sender.getUuid().toString());

            userData.msgEnabled = !userData.msgEnabled;

            if (userData.msgEnabled) {
                sender.sendMessage(LanguageManager.getMsg("msg.toggled-on"));
            } else {
                sender.sendMessage(LanguageManager.getMsg("msg.toggled-off"));
            }
            DataManager.getInstance().saveUser(sender.getUuid().toString());
        }
    }
}