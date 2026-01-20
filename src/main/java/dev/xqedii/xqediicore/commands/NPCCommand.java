package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.*;

public class NPCCommand extends AbstractPlayerCommand {

    public NPCCommand() {
        super("npc", "Manage NPCs");
        requirePermission("xqediicore.npc");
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

        if (sub.equals("reload")) {
            player.sendMessage(LanguageManager.getMsg("npc.reloading"));
            NPCManager.getInstance().spawnAll();
            player.sendMessage(LanguageManager.getMsg("npc.reloaded"));
            return;
        }

        if (sub.equals("create")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/npc create <name> [model (default: zombie)]"));
                return;
            }
            String name = args[2];

            String rawModel = (args.length > 3) ? args[3] : "zombie";

            String validModel = MobListManager.getInstance().matchMobName(rawModel);
            if (validModel == null) {
                String suggestion = MobListManager.getInstance().findSuggestion(rawModel);
                player.sendMessage(LanguageManager.getMsg("npc.model-not-found", "%model%", rawModel));
                if (suggestion != null) {
                    player.sendMessage(LanguageManager.getMsg("npc.suggestion", "%suggestion%", suggestion));
                }
                player.sendMessage(LanguageManager.getMsg("npc.defaulting"));
                validModel = "zombie";
            }

            if (DataManager.getInstance().getNPC(name) != null) {
                player.sendMessage(LanguageManager.getMsg("npc.exists"));
                return;
            }

            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            HeadRotation headRot = store.getComponent(ref, HeadRotation.getComponentType());
            Vector3f rot = (headRot != null) ? headRot.getRotation() : transform.getRotation();

            DataManager.SavedLocation loc = new DataManager.SavedLocation(transform.getPosition(), rot);
            loc.world = world.getName();

            DataManager.NPCData data = new DataManager.NPCData(name, loc, validModel);

            DataManager.getInstance().addNPC(name, data);
            NPCManager.getInstance().spawnNPC(data);

            player.sendMessage(LanguageManager.getMsg("npc.created", "%name%", name, "%model%", validModel));
            return;
        }

        if (sub.equals("remove") || sub.equals("delete")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/npc remove <name>"));
                return;
            }
            String name = args[2];
            if (DataManager.getInstance().getNPC(name) == null) {
                player.sendMessage(LanguageManager.getMsg("npc.not-found"));
                return;
            }

            NPCManager.getInstance().removeNPC(name);
            DataManager.getInstance().removeNPC(name);
            player.sendMessage(LanguageManager.getMsg("npc.removed", "%name%", name));
            return;
        }

        if (sub.equals("cmd")) {
            if (args.length < 4) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/npc cmd <set/reset> <name> [command]"));
                return;
            }
            String action = args[2];
            String name = args[3];
            DataManager.NPCData data = DataManager.getInstance().getNPC(name);

            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("npc.not-found"));
                return;
            }

            if (action.equalsIgnoreCase("reset")) {
                data.command = null;
                DataManager.getInstance().saveNPCs();
                player.sendMessage(LanguageManager.getMsg("npc.cmd-removed", "%name%", name));
            } else if (action.equalsIgnoreCase("set")) {
                if (args.length < 5) {
                    player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/npc cmd set <name> <command without />"));
                    return;
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 4; i < args.length; i++) {
                    sb.append(args[i]).append(" ");
                }
                String cmd = sb.toString().trim();

                data.command = cmd;
                DataManager.getInstance().saveNPCs();
                player.sendMessage(LanguageManager.getMsg("npc.cmd-set", "%name%", name, "%cmd%", cmd));
            }
            return;
        }

        if (sub.equals("list")) {
            player.sendMessage(LanguageManager.getMsg("npc.list-header"));
            for (DataManager.NPCData npc : DataManager.getInstance().getAllNPCs()) {
                String cmdStatus = (npc.command != null) ? " &7(Cmd: /" + npc.command + ")" : "";
                String modelInfo = " &7(Model: " + npc.skin + ")";
                player.sendMessage(LanguageManager.getMsg("npc.list-format", "%name%", npc.name, "%model%", modelInfo, "%cmd%", cmdStatus));
            }
            return;
        }

        if (sub.equals("movehere")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/npc movehere <name>"));
                return;
            }
            String name = args[2];
            DataManager.NPCData data = DataManager.getInstance().getNPC(name);
            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("npc.not-found"));
                return;
            }

            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            HeadRotation headRot = store.getComponent(ref, HeadRotation.getComponentType());
            Vector3f rot = (headRot != null) ? headRot.getRotation() : transform.getRotation();
            NPCManager.getInstance().removeNPC(name);

            data.location = new DataManager.SavedLocation(transform.getPosition(), rot);
            data.location.world = world.getName();

            DataManager.getInstance().saveNPCs();
            NPCManager.getInstance().spawnNPC(data);

            player.sendMessage(LanguageManager.getMsg("npc.moved", "%name%", name));
            return;
        }

        sendHelp(player);
    }

    private void sendHelp(PlayerRef player) {
        player.sendMessage(LanguageManager.getMsg("general.empty"));
        player.sendMessage(LanguageManager.getMsg("npc.help-header"));
        player.sendMessage(LanguageManager.getMsg("npc.help-create"));
        player.sendMessage(LanguageManager.getMsg("npc.help-remove"));
        player.sendMessage(LanguageManager.getMsg("npc.help-list"));
        player.sendMessage(LanguageManager.getMsg("npc.help-move"));
        player.sendMessage(LanguageManager.getMsg("npc.help-cmd"));
        player.sendMessage(LanguageManager.getMsg("npc.help-reset"));
        player.sendMessage(LanguageManager.getMsg("npc.help-reload"));
        player.sendMessage(LanguageManager.getMsg("general.empty"));
    }
}