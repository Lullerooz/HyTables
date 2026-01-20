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

import java.math.BigDecimal;
import java.math.RoundingMode;

public class EconomyCommands {

    private static double round(double value) {
        BigDecimal bd = BigDecimal.valueOf(value);
        bd = bd.setScale(2, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    public static class BalCommand extends AbstractPlayerCommand {
        public BalCommand(String name) {
            super(name, "Check balance");
            requirePermission("xqediicore.balance");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");
            String targetName = player.getUsername();
            String uuid = player.getUuid().toString();

            if (args.length > 1 && DataManager.getInstance().hasPermission(uuid, "xqediicore.bal.others")) {
                targetName = args[1];
                PlayerRef target = null;
                for (PlayerRef p : Universe.get().getPlayers()) {
                    if (p.getUsername().equalsIgnoreCase(targetName)) {
                        target = p;
                        break;
                    }
                }

                if (target != null) uuid = target.getUuid().toString();
                else {
                    player.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                    return;
                }
            }

            double bal = DataManager.getInstance().getUser(uuid).balance;
            player.sendMessage(LanguageManager.getMsg("economy.balance", "%player%", targetName, "%balance%", String.format("%.2f", bal)));
        }
    }

    public static class PayCommand extends AbstractPlayerCommand {
        public PayCommand() {
            super("pay", "Send money to another player");
            requirePermission("xqediicore.pay");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/pay <player> <amount>"));
                return;
            }

            String targetName = args[1];
            double amount;

            try {
                amount = Double.parseDouble(args[2]);
            } catch (NumberFormatException e) {
                player.sendMessage(LanguageManager.getMsg("general.invalid-amount"));
                return;
            }

            amount = round(amount);

            if (amount < 0.01) {
                player.sendMessage(LanguageManager.getMsg("economy.min-amount"));
                return;
            }

            if (targetName.equalsIgnoreCase(player.getUsername())) {
                player.sendMessage(LanguageManager.getMsg("economy.pay-self"));
                return;
            }

            PlayerRef target = null;
            for (PlayerRef p : Universe.get().getPlayers()) {
                if (p.getUsername().equalsIgnoreCase(targetName)) {
                    target = p;
                    break;
                }
            }

            if (target == null) {
                player.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                return;
            }

            String senderUuid = player.getUuid().toString();
            String targetUuid = target.getUuid().toString();

            DataManager.UserData senderData = DataManager.getInstance().getUser(senderUuid);
            DataManager.UserData targetData = DataManager.getInstance().getUser(targetUuid);

            if (senderData.balance < amount) {
                player.sendMessage(LanguageManager.getMsg("economy.insufficient", "%balance%", String.format("%.2f", senderData.balance)));
                return;
            }

            senderData.balance = round(senderData.balance - amount);
            targetData.balance = round(targetData.balance + amount);

            DataManager.getInstance().saveUser(senderUuid);
            DataManager.getInstance().saveUser(targetUuid);

            player.sendMessage(LanguageManager.getMsg("economy.sent", "%amount%", String.format("%.2f", amount), "%player%", target.getUsername()));
            target.sendMessage(LanguageManager.getMsg("economy.received", "%amount%", String.format("%.2f", amount), "%player%", player.getUsername()));
        }
    }

    public static class EcoCommand extends AbstractPlayerCommand {
        public EcoCommand(String name) {
            super(name, "Economy management");
            requirePermission("xqediicore.eco");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");
            if (args.length < 4) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/eco <set/give/take> <player> <amount>"));
                return;
            }

            String action = args[1].toLowerCase();
            String targetName = args[2];
            double amount;

            try {
                amount = Double.parseDouble(args[3]);
            } catch (NumberFormatException e) {
                player.sendMessage(LanguageManager.getMsg("general.invalid-amount"));
                return;
            }

            amount = round(amount);

            PlayerRef target = null;
            for (PlayerRef p : Universe.get().getPlayers()) {
                if (p.getUsername().equalsIgnoreCase(targetName)) {
                    target = p;
                    break;
                }
            }
            if (target == null) {
                player.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                return;
            }

            String uuid = target.getUuid().toString();
            DataManager.UserData data = DataManager.getInstance().getUser(uuid);

            switch (action) {
                case "set":
                    data.balance = amount;
                    break;
                case "give":
                case "add":
                    data.balance += amount;
                    break;
                case "take":
                case "remove":
                    data.balance -= amount;
                    break;
                default:
                    player.sendMessage(LanguageManager.getMsg("economy.unknown-action"));
                    return;
            }

            data.balance = round(data.balance);
            if (data.balance < 0) data.balance = 0;
            DataManager.getInstance().saveUser(uuid);

            player.sendMessage(LanguageManager.getMsg("economy.updated", "%player%", targetName, "%balance%", String.format("%.2f", data.balance)));
        }
    }
}