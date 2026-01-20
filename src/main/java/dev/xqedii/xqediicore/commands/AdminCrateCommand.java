package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import java.util.concurrent.CompletableFuture;

public class AdminCrateCommand extends AbstractCommand {

    public AdminCrateCommand() {
        super("admincrate", "Console crate management");
        requirePermission("xqediicore.admincrate");
        this.setAllowsExtraArguments(true);
    }

    @Override
    public CompletableFuture<Void> execute(CommandContext context) {
        String[] args = context.getInputString().split("\\s+");

        if (args.length < 6) {
            context.sendMessage(LanguageManager.getMsg("admincrate.usage"));
            return CompletableFuture.completedFuture(null);
        }

        String sub = args[1].toLowerCase();

        if (sub.equals("key")) {
            String action = args[2].toLowerCase();
            String targetName = args[3];
            String crateName = args[4];
            int amount;

            try {
                amount = Integer.parseInt(args[5]);
            } catch (Exception e) {
                context.sendMessage(LanguageManager.getMsg("general.invalid-amount"));
                return CompletableFuture.completedFuture(null);
            }

            DataManager.Crate crate = DataManager.getInstance().getCrate(crateName);
            if (crate == null) {
                context.sendMessage(LanguageManager.getMsg("admincrate.not-found", "%crate%", crateName));
                return CompletableFuture.completedFuture(null);
            }

            PlayerRef target = null;
            for (PlayerRef p : Universe.get().getPlayers()) {
                if (p.getUsername().equalsIgnoreCase(targetName)) target = p;
            }

            if (target == null) {
                context.sendMessage(LanguageManager.getMsg("general.player-not-found", "%name%", targetName));
                return CompletableFuture.completedFuture(null);
            }

            String targetUuid = target.getUuid().toString();
            DataManager.UserData userData = DataManager.getInstance().getUser(targetUuid);
            int current = userData.crateKeys.getOrDefault(crateName.toLowerCase(), 0);
            int newAmount = current;

            switch (action) {
                case "give":
                case "add":
                    newAmount = current + amount;
                    context.sendMessage(LanguageManager.getMsg("admincrate.gave", "%amount%", amount, "%crate%", crate.displayName, "%player%", targetName));
                    break;
                case "take":
                case "remove":
                    newAmount = current - amount;
                    context.sendMessage(LanguageManager.getMsg("admincrate.took", "%amount%", amount, "%player%", targetName));
                    break;
                case "set":
                    newAmount = amount;
                    context.sendMessage(LanguageManager.getMsg("admincrate.set", "%player%", targetName, "%amount%", amount));
                    break;
                default:
                    context.sendMessage(LanguageManager.getMsg("admincrate.unknown-action"));
                    return CompletableFuture.completedFuture(null);
            }

            newAmount = Math.max(0, newAmount);
            userData.crateKeys.put(crateName.toLowerCase(), newAmount);
            DataManager.getInstance().saveUser(targetUuid);
        }

        return CompletableFuture.completedFuture(null);
    }
}