package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.CrateManager;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import java.util.Collection;

public class CrateCommands extends AbstractPlayerCommand {

    private final String commandName;

    public CrateCommands(String name) {
        super(name, "Manage crates");
        this.commandName = name;
        requirePermission("xqediicore.crates");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        String[] args = context.getInputString().split("\\s+");
        if (args.length < 2) {
            sendHelp(player);
            return;
        }

        String sub = args[1].toLowerCase();

        if (sub.equals("list")) {
            Collection<String> crates = DataManager.getInstance().getCrateNames();

            sendHeader(player);
            player.sendMessage(LanguageManager.getMsg("crates.list-header"));

            if (crates.isEmpty()) {
                player.sendMessage(LanguageManager.getMsg("crates.none"));
            } else {
                for (String crateId : crates) {
                    DataManager.Crate c = DataManager.getInstance().getCrate(crateId);
                    player.sendMessage(LanguageManager.getMsg("crates.list-format", "%id%", c.id, "%name%", c.displayName));
                }
            }
            player.sendMessage(LanguageManager.getMsg("general.empty"));
            return;
        }

        if (sub.equals("reload")) {
            try {
                DataManager.getInstance().loadCrates();
                player.sendMessage(LanguageManager.getMsg("crates.reload-success"));
            } catch (Exception e) {
                player.sendMessage(LanguageManager.getMsg("crates.reload-fail"));
                e.printStackTrace();
            }
            return;
        }

        if (sub.equals("create")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + commandName + " create <name>"));
                return;
            }
            String name = args[2];
            if (DataManager.getInstance().getCrate(name) != null) {
                player.sendMessage(LanguageManager.getMsg("crates.exists"));
                return;
            }
            DataManager.getInstance().createCrate(name);
            player.sendMessage(LanguageManager.getMsg("crates.created", "%name%", name));
            player.sendMessage(LanguageManager.getMsg("crates.created-hint"));
            return;
        }

        if (sub.equals("remove") || sub.equals("delete")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + commandName + " remove <name>"));
                return;
            }
            String name = args[2];
            if (DataManager.getInstance().getCrate(name) == null) {
                player.sendMessage(LanguageManager.getMsg("crates.not-found"));
                return;
            }
            DataManager.getInstance().deleteCrate(name);
            player.sendMessage(LanguageManager.getMsg("crates.deleted", "%name%", name));
            return;
        }

        if (sub.equals("edit")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + commandName + " edit <name>"));
                return;
            }
            String name = args[2];
            if (DataManager.getInstance().getCrate(name) == null) {
                player.sendMessage(LanguageManager.getMsg("crates.not-found"));
                return;
            }

            Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
            if (playerEntity != null) {
                CrateManager.getInstance().startEditing(playerEntity, name);
            }
            return;
        }

        if (sub.equals("confirm")) {
            Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
            if (playerEntity != null) {
                CrateManager.getInstance().confirmEdit(playerEntity);
            }
            return;
        }

        if (sub.equals("cancel")) {
            Player playerEntity = (Player) store.getComponent(ref, Player.getComponentType());
            if (playerEntity != null) {
                CrateManager.getInstance().cancelEdit(playerEntity);
            }
            return;
        }

        if (sub.equals("location") || sub.equals("loc")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + commandName + " location <name>"));
                return;
            }
            String name = args[2];
            if (DataManager.getInstance().getCrate(name) == null) {
                player.sendMessage(LanguageManager.getMsg("crates.not-found"));
                return;
            }

            if (CrateManager.getInstance().settingLocation.containsKey(player.getUuid())) {
                CrateManager.getInstance().settingLocation.remove(player.getUuid());
                player.sendMessage(LanguageManager.getMsg("crates.loc-cancel"));
            } else {
                CrateManager.getInstance().settingLocation.put(player.getUuid(), name);
                player.sendMessage(LanguageManager.getMsg("crates.loc-start", "%name%", name));
            }
            return;
        }

        if (sub.equals("key")) {
            if (args.length < 6) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + commandName + " key <give/take/set> <player> <crate> <amount>"));
                return;
            }
            String action = args[2].toLowerCase();
            String targetName = args[3];
            String crateName = args[4];
            int amount;

            try {
                amount = Integer.parseInt(args[5]);
            } catch (Exception e) {
                player.sendMessage(LanguageManager.getMsg("general.invalid-amount"));
                return;
            }

            DataManager.Crate crate = DataManager.getInstance().getCrate(crateName);
            if (crate == null) {
                player.sendMessage(LanguageManager.getMsg("crates.not-found"));
                return;
            }

            PlayerRef target = null;
            for(PlayerRef p : Universe.get().getPlayers()) {
                if(p.getUsername().equalsIgnoreCase(targetName)) target = p;
            }
            if (target == null) {
                player.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                return;
            }

            String targetUuid = target.getUuid().toString();
            DataManager.UserData userData = DataManager.getInstance().getUser(targetUuid);
            int current = userData.crateKeys.getOrDefault(crateName.toLowerCase(), 0);
            int newAmount = current;

            switch (action) {
                case "give":
                case "add":
                    newAmount = current + amount;
                    player.sendMessage(LanguageManager.getMsg("crates.key-gave", "%amount%", amount, "%crate%", crate.displayName, "%player%", targetName));
                    target.sendMessage(LanguageManager.getMsg("crates.key-received", "%amount%", amount, "%crate%", crate.displayName));
                    break;
                case "take":
                case "remove":
                    newAmount = current - amount;
                    player.sendMessage(LanguageManager.getMsg("crates.key-took", "%amount%", amount, "%crate%", crate.displayName, "%player%", targetName));
                    break;
                case "set":
                    newAmount = amount;
                    player.sendMessage(LanguageManager.getMsg("crates.key-set", "%crate%", crate.displayName, "%amount%", amount, "%player%", targetName));
                    break;
                default:
                    player.sendMessage(LanguageManager.getMsg("admincrate.unknown-action"));
                    return;
            }

            newAmount = Math.max(0, newAmount);

            userData.crateKeys.put(crateName.toLowerCase(), newAmount);
            DataManager.getInstance().saveUser(targetUuid);

            return;
        }

        sendHelp(player);
    }

    private void sendHeader(PlayerRef player) {
        player.sendMessage(LanguageManager.getMsg("general.empty"));
        player.sendMessage(LanguageManager.getMsg("crates.header"));
        player.sendMessage(LanguageManager.getMsg("crates.sub"));
        player.sendMessage(LanguageManager.getMsg("general.empty"));
    }

    private void sendHelp(PlayerRef player) {
        sendHeader(player);
        player.sendMessage(LanguageManager.getMsg("crates.help-available"));
        player.sendMessage(LanguageManager.getMsg("crates.help-list", "%cmd%", commandName));
        player.sendMessage(LanguageManager.getMsg("crates.help-reload", "%cmd%", commandName));
        player.sendMessage(LanguageManager.getMsg("crates.help-create", "%cmd%", commandName));
        player.sendMessage(LanguageManager.getMsg("crates.help-remove", "%cmd%", commandName));
        player.sendMessage(LanguageManager.getMsg("crates.help-edit", "%cmd%", commandName));
        player.sendMessage(LanguageManager.getMsg("crates.help-loc", "%cmd%", commandName));
        player.sendMessage(LanguageManager.getMsg("crates.help-key", "%cmd%", commandName));
        player.sendMessage(LanguageManager.getMsg("general.empty"));
    }
}