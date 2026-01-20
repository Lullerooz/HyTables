package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

public class MultiWorldCommand extends AbstractPlayerCommand {

    public MultiWorldCommand() {
        super("mv", "MultiVerse management");
        requirePermission("xqediicore.mv");
        setAllowsExtraArguments(true);

        addSubCommand(new CreateCommand());
        addSubCommand(new TpCommand());
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        player.sendMessage(LanguageManager.getMsg("multiverse.header"));
        player.sendMessage(LanguageManager.getMsg("multiverse.help-create"));
        player.sendMessage(LanguageManager.getMsg("multiverse.help-tp"));
    }

    public static class CreateCommand extends AbstractPlayerCommand {
        public CreateCommand() {
            super("create", "Create a new world");
            requirePermission("xqediicore.mvcreate");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");

            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/mv create <name> [void]"));
                return;
            }

            String worldName = args[2];
            String type = "NORMAL";

            if (DataManager.getInstance().worldExists(worldName)) {
                player.sendMessage(LanguageManager.getMsg("multiverse.exists", "%world%", worldName));
                return;
            }

            if (args.length > 3) {
                String param = args[3].toLowerCase();

                if (param.contains("void")) {
                    type = "VOID";
                }
            }

            player.sendMessage(LanguageManager.getMsg("multiverse.creating", "%world%", worldName, "%type%", type));

            DataManager.getInstance().registerWorld(worldName, type);

            player.sendMessage(LanguageManager.getMsg("multiverse.created"));
        }
    }

    public static class TpCommand extends AbstractPlayerCommand {
        public TpCommand() {
            super("tp", "Teleport to a world");
            requirePermission("xqediicore.mvtp");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");

            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/mv tp <worldName>"));
                return;
            }

            String targetWorldName = args[2];
            World targetWorld = Universe.get().getWorld(targetWorldName);

            if (targetWorld == null) {
                if (DataManager.getInstance().worldExists(targetWorldName)) {
                    player.sendMessage(LanguageManager.getMsg("multiverse.loading"));
                    Universe.get().loadWorld(targetWorldName);
                    player.sendMessage(LanguageManager.getMsg("multiverse.loading-wait"));
                    return;
                }

                player.sendMessage(LanguageManager.getMsg("multiverse.not-loaded", "%world%", targetWorldName));
                return;
            }

            Vector3d pos = new Vector3d(0, 100, 0);
            Vector3f rot = new Vector3f(0, 0, 0);

            Teleport teleport = new Teleport(targetWorld, pos, rot);

            ref.getStore().putComponent(ref, Teleport.getComponentType(), teleport);

            player.sendMessage(LanguageManager.getMsg("multiverse.teleporting", "%world%", targetWorldName));
        }
    }
}