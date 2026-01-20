package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.GameRuleManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

public class GameruleCommand extends AbstractPlayerCommand {

    public GameruleCommand() {
        super("gamerule", "Set game rules for current world");
        requirePermission("xqediicore.gamerule");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        String[] args = context.getInputString().split("\\s+");

        if (args.length < 3) {
            player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/gamerule <rule> <true/false>"));
            player.sendMessage(LanguageManager.getMsg("gamerule.available"));
            return;
        }

        String rule = args[1];
        String valStr = args[2].toLowerCase();
        boolean value;

        if (valStr.equals("true")) value = true;
        else if (valStr.equals("false")) value = false;
        else {
            player.sendMessage(LanguageManager.getMsg("gamerule.val-error"));
            return;
        }

        if (!rule.equals("doDaylightCycle") && !rule.equals("doWeatherCycle")) {
            player.sendMessage(LanguageManager.getMsg("gamerule.unknown", "%rule%", rule));
            return;
        }

        DataManager.getInstance().setGamerule(world.getName(), rule, value);

        GameRuleManager.applyRules(world);

        player.sendMessage(LanguageManager.getMsg("gamerule.set", "%rule%", rule, "%value%", value, "%world%", world.getName()));
    }
}