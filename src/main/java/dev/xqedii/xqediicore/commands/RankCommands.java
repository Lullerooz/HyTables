package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import java.util.concurrent.TimeUnit;

public class RankCommands {

    public static class RankCommand extends AbstractPlayerCommand {
        public RankCommand(String name) {
            super(name, "Permission management");
            requirePermission("xqediicore.rank");
            setAllowsExtraArguments(true);

            this.addSubCommand(new UserCommand());
            this.addSubCommand(new GroupCommand());
            this.addSubCommand(new ReloadCommand());
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            sendHeader(player);
            player.sendMessage(LanguageManager.getMsg("rank.help-header"));
            player.sendMessage(LanguageManager.getMsg("rank.help-user"));
            player.sendMessage(LanguageManager.getMsg("rank.help-group"));
            player.sendMessage(LanguageManager.getMsg("rank.help-reload"));
            player.sendMessage(LanguageManager.getMsg("general.empty"));
        }
    }

    public static class ReloadCommand extends AbstractPlayerCommand {
        public ReloadCommand() {
            super("reload", "Reloads ranks.yml configuration");
            requirePermission("xqediicore.configreload");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            try {
                DataManager.getInstance().reloadRanks();
                player.sendMessage(LanguageManager.getMsg("general.reload-success"));
            } catch (Exception e) {
                player.sendMessage(LanguageManager.getMsg("general.reload-fail"));
                e.printStackTrace();
            }
        }
    }

    public static class UserCommand extends AbstractPlayerCommand {
        public UserCommand() {
            super("user", "User management");
            requirePermission("xqediicore.rankuser");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");
            int startIdx = -1;
            for (int i = 0; i < args.length; i++) if (args[i].equalsIgnoreCase("user")) startIdx = i;

            if (startIdx == -1 || args.length <= startIdx + 2) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.user-header"));
                player.sendMessage(LanguageManager.getMsg("rank.user-info"));
                player.sendMessage(LanguageManager.getMsg("rank.user-parent"));
                player.sendMessage(LanguageManager.getMsg("rank.user-perm"));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                return;
            }

            String targetName = args[startIdx + 1];
            String action = args[startIdx + 2].toLowerCase();

            PlayerRef target = null;
            for (PlayerRef p : world.getPlayerRefs()) if (p.getUsername().equalsIgnoreCase(targetName)) target = p;

            if (target == null) {
                player.sendMessage(LanguageManager.getMsg("general.player-not-found", "%name%", targetName));
                return;
            }
            String uuid = target.getUuid().toString();
            DataManager.UserData userData = DataManager.getInstance().getUser(uuid);

            switch (action) {
                case "info":
                    sendHeader(player);
                    player.sendMessage(LanguageManager.getMsg("rank.info-header", "%player%", target.getUsername()));
                    player.sendMessage(LanguageManager.getMsg("rank.info-rank", "%rank%", userData.rank));
                    if (userData.tempRank != null) {
                        long left = (userData.tempRankExpiry - System.currentTimeMillis()) / 1000;
                        player.sendMessage(LanguageManager.getMsg("rank.info-temp", "%rank%", userData.tempRank, "%time%", left));
                    }
                    player.sendMessage(LanguageManager.getMsg("rank.info-perms", "%count%", userData.permissions.size()));
                    player.sendMessage(LanguageManager.getMsg("general.empty"));
                    break;

                case "parent":
                    handleUserParent(player, args, startIdx + 3, uuid, userData, targetName);
                    break;

                case "permission":
                    handleUserPermission(player, args, startIdx + 3, uuid, userData, targetName);
                    break;

                default:
                    player.sendMessage(LanguageManager.getMsg("economy.unknown-action"));
                    break;
            }
        }

        private void handleUserParent(PlayerRef player, String[] args, int idx, String uuid, DataManager.UserData userData, String targetName) {
            if (args.length <= idx) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.user-header"));
                player.sendMessage(LanguageManager.getMsg("rank.user-parent"));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                return;
            }
            String sub = args[idx].toLowerCase();

            if (sub.equals("set")) {
                if (args.length <= idx + 1) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank user " + targetName + " parent set <rank>"));
                    return;
                }
                String rankName = args[idx + 1];
                if (DataManager.getInstance().getRank(rankName) == null) {
                    player.sendMessage(LanguageManager.getMsg("rank.rank-not-found", "%rank%", rankName));
                    return;
                }
                userData.rank = rankName;
                DataManager.getInstance().saveData();
                player.sendMessage(LanguageManager.getMsg("rank.parent-set", "%player%", targetName, "%rank%", rankName));
            } else if (sub.equals("addtemp")) {
                if (args.length <= idx + 2) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank user " + targetName + " parent addtemp <rank> <time>"));
                    return;
                }
                String rankName = args[idx + 1];
                String timeStr = args[idx + 2];
                if (DataManager.getInstance().getRank(rankName) == null) {
                    player.sendMessage(LanguageManager.getMsg("rank.rank-not-found", "%rank%", rankName));
                    return;
                }
                long duration = parseDuration(timeStr);
                if (duration <= 0) {
                    player.sendMessage(LanguageManager.getMsg("rank.invalid-time"));
                    return;
                }
                userData.tempRank = rankName;
                userData.tempRankExpiry = System.currentTimeMillis() + duration;
                DataManager.getInstance().saveData();
                player.sendMessage(LanguageManager.getMsg("rank.temp-added", "%rank%", rankName, "%player%", targetName, "%time%", timeStr));
            } else if (sub.equals("removetemp")) {
                userData.tempRank = null;
                userData.tempRankExpiry = 0;
                DataManager.getInstance().saveData();
                player.sendMessage(LanguageManager.getMsg("rank.temp-removed", "%player%", targetName));
            }
        }

        private void handleUserPermission(PlayerRef player, String[] args, int idx, String uuid, DataManager.UserData userData, String targetName) {
            if (args.length <= idx) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.user-perm"));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                return;
            }
            String sub = args[idx].toLowerCase();

            if (sub.equals("set") || sub.equals("add")) {
                if (args.length <= idx + 1) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank user " + targetName + " permission set <node>"));
                    return;
                }
                String perm = args[idx + 1];
                if (userData.permissions.contains(perm)) {
                    player.sendMessage(LanguageManager.getMsg("rank.perm-exists", "%perm%", perm));
                    return;
                }
                userData.permissions.add(perm);
                DataManager.getInstance().saveUser(uuid);
                player.sendMessage(LanguageManager.getMsg("rank.perm-added", "%perm%", perm, "%player%", targetName));
            } else if (sub.equals("remove") || sub.equals("unset")) {
                if (args.length <= idx + 1) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank user " + targetName + " permission remove <node>"));
                    return;
                }
                String perm = args[idx + 1];
                if (!userData.permissions.contains(perm)) {
                    player.sendMessage(LanguageManager.getMsg("rank.perm-missing", "%perm%", perm));
                    return;
                }
                userData.permissions.remove(perm);
                DataManager.getInstance().saveUser(uuid);
                player.sendMessage(LanguageManager.getMsg("rank.perm-removed", "%perm%", perm, "%player%", targetName));
            } else if (sub.equals("list") || sub.equals("info")) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.perm-list", "%player%", targetName));
                if (userData.permissions.isEmpty()) {
                    player.sendMessage(LanguageManager.getMsg("crates.none"));
                } else {
                    for (String p : userData.permissions) {
                        player.sendMessage(LanguageManager.getMsg("general.list-bullet", "%text%", p));
                    }
                }
                player.sendMessage(LanguageManager.getMsg("general.empty"));
            } else if (sub.equals("clear")) {
                userData.permissions.clear();
                DataManager.getInstance().saveUser(uuid);
                player.sendMessage(LanguageManager.getMsg("rank.perm-cleared", "%player%", targetName));
            }
        }
    }

    public static class GroupCommand extends AbstractPlayerCommand {
        public GroupCommand() {
            super("group", "Group management");
            requirePermission("xqediicore.rankgroup");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");
            int startIdx = -1;
            for (int i = 0; i < args.length; i++) if (args[i].equalsIgnoreCase("group")) startIdx = i;

            if (startIdx != -1 && args.length > startIdx + 1 && args[startIdx + 1].equalsIgnoreCase("list")) {
                String ranks = String.join("&7, &f", DataManager.getInstance().getRanks());
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.group-info", "%group%", "Available Groups"));
                player.sendMessage(LanguageManager.getMsg("general.list-bullet", "%text%", ranks));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                return;
            }

            if (startIdx == -1 || args.length <= startIdx + 2) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.help-group"));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                return;
            }

            String firstArg = args[startIdx + 1];
            String secondArg = args[startIdx + 2];

            if (firstArg.equalsIgnoreCase("create")) {
                String name = secondArg;
                if (DataManager.getInstance().getRank(name) != null) {
                    player.sendMessage(LanguageManager.getMsg("rank.group-exists"));
                    return;
                }
                DataManager.getInstance().createRank(name);
                player.sendMessage(LanguageManager.getMsg("rank.group-created", "%group%", name));
                return;
            }

            if (firstArg.equalsIgnoreCase("delete")) {
                String name = secondArg;
                if (DataManager.getInstance().getRank(name) == null) {
                    player.sendMessage(LanguageManager.getMsg("rank.group-not-found"));
                    return;
                }
                DataManager.getInstance().deleteRank(name);
                player.sendMessage(LanguageManager.getMsg("rank.group-deleted", "%group%", name));
                return;
            }

            String groupName = firstArg;
            String action = secondArg.toLowerCase();

            DataManager.Rank rank = DataManager.getInstance().getRank(groupName);

            if (rank == null) {
                player.sendMessage(LanguageManager.getMsg("rank.group-not-found"));
                return;
            }

            switch (action) {
                case "info":
                    sendHeader(player);
                    player.sendMessage(LanguageManager.getMsg("rank.group-info", "%group%", rank.name));
                    player.sendMessage(LanguageManager.getMsg("rank.group-prefix", "%prefix%", rank.prefix));
                    player.sendMessage(LanguageManager.getMsg("rank.info-perms", "%count%", rank.permissions.size()));
                    player.sendMessage(LanguageManager.getMsg("general.empty"));
                    break;

                case "permission":
                    handleGroupPermission(player, args, startIdx + 3, rank, groupName);
                    break;

                case "meta":
                    handleGroupMeta(player, args, startIdx + 3, rank, groupName);
                    break;

                default:
                    player.sendMessage(LanguageManager.getMsg("economy.unknown-action"));
                    break;
            }
        }

        private void handleGroupPermission(PlayerRef player, String[] args, int idx, DataManager.Rank rank, String groupName) {
            if (args.length <= idx) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.group-perm"));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                return;
            }
            String sub = args[idx].toLowerCase();

            if (sub.equals("set") || sub.equals("add")) {
                if (args.length <= idx + 1) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank group " + groupName + " permission set <node>"));
                    return;
                }
                String perm = args[idx + 1];
                if (rank.permissions.contains(perm)) {
                    player.sendMessage(LanguageManager.getMsg("rank.perm-exists", "%perm%", perm));
                    return;
                }
                rank.permissions.add(perm);
                DataManager.getInstance().saveData();
                player.sendMessage(LanguageManager.getMsg("rank.group-perm-added", "%perm%", perm, "%group%", rank.name));
            } else if (sub.equals("remove") || sub.equals("delete")) {
                if (args.length <= idx + 1) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank group " + groupName + " permission remove <node>"));
                    return;
                }
                String perm = args[idx + 1];
                if (!rank.permissions.contains(perm)) {
                    player.sendMessage(LanguageManager.getMsg("rank.perm-missing", "%perm%", perm));
                    return;
                }
                rank.permissions.remove(perm);
                DataManager.getInstance().saveData();
                player.sendMessage(LanguageManager.getMsg("rank.group-perm-removed", "%perm%", perm, "%group%", rank.name));
            } else if (sub.equals("list") || sub.equals("info")) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("rank.perm-list", "%player%", rank.name));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                for (String p : rank.permissions) {
                    player.sendMessage(LanguageManager.getMsg("general.list-bullet", "%text%", p));
                }
                player.sendMessage(LanguageManager.getMsg("general.empty"));
            } else if (sub.equals("clear")) {
                rank.permissions.clear();
                DataManager.getInstance().saveData();
                player.sendMessage(LanguageManager.getMsg("rank.group-perm-cleared", "%group%", rank.name));
            }
        }

        private void handleGroupMeta(PlayerRef player, String[] args, int idx, DataManager.Rank rank, String groupName) {
            if (args.length <= idx) {
                sendHeader(player);
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank group " + groupName + " meta setprefix <prefix>"));
                player.sendMessage(LanguageManager.getMsg("general.empty"));
                return;
            }
            String sub = args[idx].toLowerCase();

            if (sub.equals("setprefix")) {
                if (args.length <= idx + 1) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rank group " + groupName + " meta setprefix <prefix>"));
                    return;
                }

                StringBuilder prefixBuilder = new StringBuilder();
                for (int i = idx + 1; i < args.length; i++) prefixBuilder.append(args[i]).append(" ");
                String newPrefix = prefixBuilder.toString().trim();

                rank.prefix = newPrefix;
                DataManager.getInstance().saveData();
                player.sendMessage(LanguageManager.getMsg("rank.group-prefix-set", "%prefix%", newPrefix));
            }
        }
    }

    private static void sendHeader(PlayerRef player) {
        player.sendMessage(LanguageManager.getMsg("general.empty"));
        player.sendMessage(LanguageManager.getMsg("rank.main-header"));
        player.sendMessage(LanguageManager.getMsg("rank.main-sub"));
        player.sendMessage(LanguageManager.getMsg("general.empty"));
    }

    private static long parseDuration(String input) {
        try {
            long val = Long.parseLong(input.substring(0, input.length() - 1));
            char unit = input.toLowerCase().charAt(input.length() - 1);
            switch (unit) {
                case 's': return TimeUnit.SECONDS.toMillis(val);
                case 'm': return TimeUnit.MINUTES.toMillis(val);
                case 'h': return TimeUnit.HOURS.toMillis(val);
                case 'd': return TimeUnit.DAYS.toMillis(val);
                default: return 0;
            }
        } catch (Exception e) {
            return 0;
        }
    }
}